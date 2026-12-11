package com.sahil.library.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * A {@link ConnectionFactory} backed by JDBC {@link java.sql.DriverManager}.
 *
 * <p>Connection settings are read from environment variables so that no
 * credentials are committed:
 * <ul>
 *   <li>{@code JDBC_URL} (default {@code jdbc:postgresql://localhost:5432/library})</li>
 *   <li>{@code JDBC_USER} (default {@code postgres})</li>
 *   <li>{@code JDBC_PASSWORD} (default {@code postgres})</li>
 * </ul>
 */
public class Database implements ConnectionFactory {

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** Builds a Database from environment variables, falling back to local defaults. */
    public static Database fromEnvironment() {
        String url = envOrDefault("JDBC_URL", "jdbc:postgresql://localhost:5432/library");
        String user = envOrDefault("JDBC_USER", "postgres");
        String password = envOrDefault("JDBC_PASSWORD", "postgres");
        return new Database(url, user, password);
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return java.sql.DriverManager.getConnection(url, user, password);
    }

    /**
     * Runs the bundled {@code schema.sql} against the given factory. Safe to run
     * repeatedly because every statement uses {@code IF NOT EXISTS}.
     */
    public static void initSchema(ConnectionFactory factory) throws SQLException {
        String sql = readResource("/schema.sql");
        try (Connection conn = factory.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String statement : sql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        }
    }

    private static String readResource(String path) {
        try (InputStream in = Database.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Resource not found: " + path);
            }
            return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read " + path, e);
        }
    }
}
