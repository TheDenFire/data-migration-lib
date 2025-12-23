# data-migration-lib

Библиотека на Java для вызова существующих SQL/PLpgSQL-процедур миграции данных между филиалами, DWH и витриной. В комплекте — демонстрационный модуль `test-modult` для запуска сценария end-to-end.

В исходной реализации, база данных реализована по архитектуре Звезды и имеет общее храниище данных, которое позволяет мигрировать данные, делать резервные копии одновременно всех филлиалов разом и имеет много других преимуществ.

## Структура проекта
- `migration` — библиотека:
  - `DatabaseConfig` — настройка пула HikariCP.
  - `DwhMigrationService` — вызов `call dwh.load_dwh_from_branches()`.
  - `BranchRestoreService` — вызов `call dwh.restore_branch_from_dwh(target_branch, start_date, end_date)`.
  - `DatamartRefreshService` — вызов `call datamart.refresh_datamart_weekly_sales(start_date, end_date)`.
  - `MigrationException`, `MigrationDelta` — исключение и агрегатор изменений.
- `test-modult` — пример использования библиотеки (main-класс `ru.itmo.Main`).

## Требования
- Java 21+
- Maven 3.9+
- PostgreSQL, в БД должны существовать схемы/процедуры:
  - `dwh.load_dwh_from_branches()`
  - `dwh.restore_branch_from_dwh(target_branch varchar, start_date date, end_date date)`
  - `datamart.refresh_datamart_weekly_sales(start_date date, end_date date)`
  - таблицы `branch_west.*`, `branch_east.*`, `dwh.*`, `datamart.*` (Смотреть под свою реализацию)

Пример кода:
```java
DatabaseConfig cfg = new DatabaseConfig(jdbcUrl, user, pass);
DwhMigrationService dwh = new DwhMigrationService(cfg);
BranchRestoreService br = new BranchRestoreService(cfg);
DatamartRefreshService dm = new DatamartRefreshService(cfg);

MigrationDelta dwhDelta = dwh.loadFromBranches();
MigrationDelta westDelta = br.restoreBranch("branch_west", startDate, endDate);
MigrationDelta eastDelta = br.restoreBranch("branch_east", startDate, endDate);
int dmCount = dm.refreshWeeklySales(startDate, endDate);
```

`MigrationDelta` возвращает:
- `getTotal()` — суммарный прирост строк;
- `getTableDiffs()` — дельта по таблицам (ключи вида `schema.table`).

## Настройки подключения
`DatabaseConfig` использует HikariCP (pool size 10, таймауты заданы в коде). При необходимости измените параметры в `migration/src/main/java/ru/itmo/config/DatabaseConfig.java`.
