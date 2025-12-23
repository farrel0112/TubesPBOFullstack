package org.tubespbo.db;

import java.sql.Connection;

/**
 * Abstraction for obtaining database connections.
 */
public interface ConnectionProvider {
    Connection getConnection();
}
