package ru.itmo.exeption;

/**
 * Базовое исключение для операций миграции данных.
 */
public class MigrationException extends Exception {

    public MigrationException(String message) {
        super(message);
    }

    public MigrationException(String message, Throwable cause) {
        super(message, cause);
    }
}


