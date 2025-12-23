package org.tubespbo.db;

import org.tubespbo.config.DatabaseConfig;
import org.tubespbo.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC-based MySQL connection provider using {@link DatabaseConfig} for settings.
 */
public class MySqlConnectionProvider implements ConnectionProvider {
    private final DatabaseConfig config;

    public MySqlConnectionProvider(DatabaseConfig config) {
        this.config = config;
    }

    @Override
    public Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(config.jdbcUrl(), config.toProperties());
        } catch (ClassNotFoundException | SQLException ex) {
            throw new DatabaseException("Gagal membuat koneksi ke database MySQL", ex);
        }
    }
}
