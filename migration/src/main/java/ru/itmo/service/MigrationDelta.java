package ru.itmo.service;

import java.util.Collections;
import java.util.Map;

/**
 * Результат выполнения миграции с детализацией по таблицам.
 */
public class MigrationDelta {

    private final Map<String, Integer> tableDiffs;
    private final int total;

    public MigrationDelta(Map<String, Integer> tableDiffs) {
        this.tableDiffs = Map.copyOf(tableDiffs);
        this.total = tableDiffs.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Изменения по таблицам.
     */
    public Map<String, Integer> getTableDiffs() {
        return Collections.unmodifiableMap(tableDiffs);
    }

    /**
     * Суммарное изменение строк по всем таблицам.
     */
    public int getTotal() {
        return total;
    }
}


