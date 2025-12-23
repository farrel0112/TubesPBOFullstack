package org.tubespbo.migration;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.exception.DatabaseException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Executes the registered migrations sequentially using a single database connection.
 */
public class MigrationRunner {
    private final ConnectionProvider connectionProvider;
    private final List<Migration> migrations;

    public MigrationRunner(ConnectionProvider connectionProvider, List<Migration> migrations) {
        this.connectionProvider = connectionProvider;
        this.migrations = migrations;
    }

    public void run() {
        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);
            for (Migration migration : migrations) {
                try {
                    migration.apply(connection);
                } catch (SQLException migrationError) {
                    connection.rollback();
                    throw new DatabaseException("Migrasi gagal pada langkah: " + migration.getName(), migrationError);
                }
            }
            connection.commit();
        } catch (SQLException error) {
            throw new DatabaseException("Gagal menjalankan seluruh migrasi database", error);
        }
    }
}
