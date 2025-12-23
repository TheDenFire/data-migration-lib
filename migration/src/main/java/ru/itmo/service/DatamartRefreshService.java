package ru.itmo.service;

import ru.itmo.config.DatabaseConfig;
import ru.itmo.exeption.MigrationException;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.Objects;

public class DatamartRefreshService {

    private final DatabaseConfig config;

    public DatamartRefreshService(DatabaseConfig config) {
        this.config = Objects.requireNonNull(config, "config must not be null");
    }

    /**
     * Обновляет витрину данных за указанный период
     */
    public int refreshWeeklySales(java.time.LocalDate startDate, java.time.LocalDate endDate) throws MigrationException {
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(endDate, "endDate must not be null");

        if (startDate.isAfter(endDate)) {
            throw new MigrationException("Дата начала не может быть позже даты окончания");
        }

        try (Connection conn = config.getDataSource().getConnection();
             CallableStatement stmt = conn.prepareCall("call datamart.refresh_datamart_weekly_sales(?, ?)")) {

            conn.setAutoCommit(false);
            int before = datamartRowCount(conn);
            stmt.setDate(1, Date.valueOf(startDate));
            stmt.setDate(2, Date.valueOf(endDate));
            stmt.execute();
            int after = datamartRowCount(conn);
            conn.commit();
            return Math.max(0, after - before);

        } catch (SQLException e) {
            throw new MigrationException("Ошибка при обновлении витрины данных", e);
        }
    }

    private int datamartRowCount(Connection conn) throws SQLException {
        return count(conn, "datamart", "fact_weekly_sales");
    }

    private int count(Connection conn, String schema, String table) throws SQLException {
        String sql = "select count(*) from " + schema + "." + table;
        try (var ps = conn.prepareStatement(sql);
             var rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }
}

