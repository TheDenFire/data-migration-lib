package ru.itmo.service;

import ru.itmo.config.DatabaseConfig;
import ru.itmo.exeption.MigrationException;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class BranchRestoreService {

    private final DatabaseConfig config;
    private static final Set<String> ALLOWED_BRANCHES = Set.of("branch_west", "branch_east");

    public BranchRestoreService(DatabaseConfig config) {
        this.config = Objects.requireNonNull(config, "config must not be null");
    }

    /**
     * Восстанавливает данные в указанный филиал из DWH за период
     *
     * @param targetBranch "branch_west" или "branch_east"
     * @param startDate    начальная дата (включительно)
     * @param endDate      конечная дата (включительно)
     */
    public MigrationDelta restoreBranch(String targetBranch, java.time.LocalDate startDate, java.time.LocalDate endDate) throws MigrationException {
        Objects.requireNonNull(targetBranch, "targetBranch must not be null");
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(endDate, "endDate must not be null");

        if (!ALLOWED_BRANCHES.contains(targetBranch)) {
            throw new MigrationException("targetBranch должен быть 'branch_west' или 'branch_east'");
        }
        if (startDate.isAfter(endDate)) {
            throw new MigrationException("Дата начала не может быть позже даты окончания");
        }

        String sql = "call dwh.restore_branch_from_dwh(?, ?, ?)";
        try (Connection conn = config.getDataSource().getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            conn.setAutoCommit(false);
            Map<String, Integer> before = branchRowCount(conn, targetBranch);
            stmt.setString(1, targetBranch);
            stmt.setDate(2, Date.valueOf(startDate));
            stmt.setDate(3, Date.valueOf(endDate));
            stmt.execute();
            Map<String, Integer> after = branchRowCount(conn, targetBranch);
            conn.commit();
            return delta(before, after);
        } catch (SQLException e) {
            throw new MigrationException("Ошибка при восстановлении филиала " + targetBranch, e);
        }
    }

    /**
     * Подсчитывает строки по ключевым таблицам филиала.
     */
    private Map<String, Integer> branchRowCount(Connection conn, String schema) throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put(schema + ".Customer", count(conn, schema, "Customer"));
        counts.put(schema + ".Category", count(conn, schema, "Category"));
        counts.put(schema + ".Product", count(conn, schema, "Product"));
        counts.put(schema + ".ProductCategory", count(conn, schema, "ProductCategory"));
        counts.put(schema + ".TransactionHeader", count(conn, schema, "TransactionHeader"));
        counts.put(schema + ".TransactionDetail", count(conn, schema, "TransactionDetail"));
        return counts;
    }

    private int count(Connection conn, String schema, String table) throws SQLException {
        String sql = "select count(*) from " + schema + "." + table;
        try (var ps = conn.prepareStatement(sql);
             var rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private MigrationDelta delta(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> diff = new LinkedHashMap<>();
        for (var entry : before.entrySet()) {
            String table = entry.getKey();
            int b = entry.getValue();
            int a = after.getOrDefault(table, b);
            diff.put(table, Math.max(0, a - b));
        }
        return new MigrationDelta(diff);
    }
}

