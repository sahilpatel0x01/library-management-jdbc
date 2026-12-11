package com.sahil.library.db;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Supplies JDBC connections. Abstracting this lets the application run against
 * PostgreSQL while the tests run against an in-memory H2 database.
 */
@FunctionalInterface
public interface ConnectionFactory {
    Connection getConnection() throws SQLException;
}
