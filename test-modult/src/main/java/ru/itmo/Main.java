package ru.itmo;
import ru.itmo.config.DatabaseConfig;
import ru.itmo.exeption.MigrationException;
import ru.itmo.service.BranchRestoreService;
import ru.itmo.service.DatamartRefreshService;
import ru.itmo.service.DwhMigrationService;
import ru.itmo.service.MigrationDelta;

import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        String jdbcUrl = "jdbc:postgresql://localhost:5433/storage";
        String username = "super_migration_user";
        String password = "password";

        DatabaseConfig config = new DatabaseConfig(jdbcUrl, username, password);

        DwhMigrationService dwhService = new DwhMigrationService(config);
        BranchRestoreService branchService = new BranchRestoreService(config);
        DatamartRefreshService datamartService = new DatamartRefreshService(config);
        LocalDate start = LocalDate.parse("2022-11-18");
        LocalDate end = LocalDate.now();

        try {
            MigrationDelta dwhDelta = dwhService.loadFromBranches();
            printDelta("изменено строк в DWH", dwhDelta);

            MigrationDelta branchWestDelta = branchService.restoreBranch("branch_west", start, end);
            printDelta("Изменено строк в branch_west", branchWestDelta);

            MigrationDelta branchEastDelta = branchService.restoreBranch("branch_east", start, end);
            printDelta("Изменено строк в branch_east", branchEastDelta);

            int dmCount = datamartService.refreshWeeklySales(start, end);
            System.out.println("Изменено строк: " + dmCount);

        } catch (MigrationException e) {
            System.err.println("Ошибка миграции: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void printDelta(String title, MigrationDelta delta) {
        System.out.println(title + ": " + delta.getTotal());
        delta.getTableDiffs().forEach((table, cnt) ->
                System.out.println("  " + table + " -> " + cnt));
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Не задана переменная окружения " + name);
        }
        return value;
    }
}