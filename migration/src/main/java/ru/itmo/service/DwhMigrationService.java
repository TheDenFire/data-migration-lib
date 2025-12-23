package ru.itmo.service;

import ru.itmo.config.DatabaseConfig;
import ru.itmo.exeption.MigrationException;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class DwhMigrationService {

    private final DatabaseConfig config;

    public DwhMigrationService(DatabaseConfig config) {
        this.config = Objects.requireNonNull(config, "config must not be null");
    }

    /**
     * Загружает данные из филиалов в DWH и возвращает детальный результат по таблицам.
     */
    public MigrationDelta loadFromBranches() throws MigrationException {
        try (Connection conn = config.getDataSource().getConnection();
             CallableStatement stmt = conn.prepareCall("call dwh.load_dwh_from_branches()")) {
            conn.setAutoCommit(false);

            Map<String, Integer> before = dwhRowCount(conn);
            stmt.execute();
            Map<String, Integer> after = dwhRowCount(conn);
            conn.commit();
            return delta(before, after);
        } catch (SQLException e) {
            throw new MigrationException("Ошибка при наполнении DWH", e);
        }
    }

    /**
     * Подсчитывает строки по ключевым таблицам DWH.
     */
    private Map<String, Integer> dwhRowCount(Connection conn) throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("dwh.dim_customer", count(conn, "dwh", "dim_customer"));
        counts.put("dwh.dim_product", count(conn, "dwh", "dim_product"));
        counts.put("dwh.dim_category", count(conn, "dwh", "dim_category"));
        counts.put("dwh.dim_receipt", count(conn, "dwh", "dim_receipt"));
        counts.put("dwh.fact_sales", count(conn, "dwh", "fact_sales"));
        counts.put("dwh.bridge_product_category", count(conn, "dwh", "bridge_product_category"));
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

