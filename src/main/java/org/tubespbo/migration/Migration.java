package org.tubespbo.migration;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Contract for database schema migrations.
 */
public interface Migration {
    String getName();

    void apply(Connection connection) throws SQLException;
}
