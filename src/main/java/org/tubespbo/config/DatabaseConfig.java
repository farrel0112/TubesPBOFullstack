package org.tubespbo.config;

import java.util.Objects;
import java.util.Properties;

/**
 * Holds database connection configuration and exposes helpers to build JDBC properties.
 */
public final class DatabaseConfig {
    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;

    private DatabaseConfig(String host, int port, String database, String username, String password) {
        this.host = Objects.requireNonNull(host, "host");
        this.port = port;
        this.database = Objects.requireNonNull(database, "database");
        this.username = Objects.requireNonNull(username, "username");
        this.password = Objects.requireNonNull(password, "password");
    }

    public static DatabaseConfig fromEnv() {
        String host = getEnvOrDefault("DB_HOST", "127.0.0.1");
        int port = parsePort(getEnvOrDefault("DB_PORT", "3306"));
        String database = getEnvOrDefault("DB_NAME", "tubes_pbo_attendance");
        String username = getEnvOrDefault("DB_USERNAME", "root");
        String password = getEnvOrDefault("DB_PASSWORD", "PassBaruKuat123!");

        return new DatabaseConfig(host, port, database, username, password);
    }

    public String jdbcUrl() {
        return String.format(
                "jdbc:mysql://%s:%d/%s?createDatabaseIfNotExist=true&serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true",
                host,
                port,
                database
        );
    }

    public Properties toProperties() {
        Properties properties = new Properties();
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        properties.setProperty("autoReconnect", "true");
        return properties;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getDatabase() {
        return database;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    private static String getEnvOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static int parsePort(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return 3306;
        }
    }
}
