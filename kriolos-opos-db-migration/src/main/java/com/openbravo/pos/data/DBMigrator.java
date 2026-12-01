/*
 * Copyright (C) 2022 KriolOS
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.openbravo.pos.data;


import com.openbravo.basic.BasicException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.DatabaseException;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;

/**
 *
 * @author poolborges
 */
public class DBMigrator {

    public static final String MASTER_CHANGELOG = "pos_liquidbase/db-changelog-master.xml";
    public static final String DEFAULT_CONTEXT = "pos-database-update";

    private static final Logger LOGGER = Logger.getLogger(DBMigrator.class.getName());

    public static void main(String[] args) throws SQLException {
        // Standalone entrypoint reserved for future CLI migration tooling
    }

    public static void execDBMigration(com.openbravo.data.loader.Session dbSession) throws BasicException {
        LOGGER.info("Database Migration init");
        Connection conn = null;
        try {
            conn = dbSession.getConnection();
            execDBMigration(conn);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "DB Migration Exception: ", ex);
            throw new BasicException("DB Migration Exception: ", ex);
        } finally {
            if (conn != null) {
                try {
                    if (!conn.getAutoCommit()) {
                        conn.commit();
                        conn.setAutoCommit(true);
                    }
                } catch (SQLException ex) {
                    LOGGER.log(Level.WARNING, "Exception restoring connection autoCommit after migration: ", ex);
                }
            }
        }
    }

    /**
     * Executes the master Liquibase changelog against an open JDBC {@link Connection}.
     * Does not close the caller's connection.
     */
    public static void execDBMigration(Connection conn) throws BasicException {
        try {
            JdbcConnection connLiquibase = new JdbcConnection(conn);
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(connLiquibase);
            Liquibase liquibase = new Liquibase(
                    MASTER_CHANGELOG,
                    new ClassLoaderResourceAccessor(DBMigrator.class.getClassLoader()),
                    database);
            liquibase.update(DEFAULT_CONTEXT);
        } catch (DatabaseException ex) {
            LOGGER.log(Level.SEVERE, "DB Migration Exception: ", ex);
            throw new BasicException("DB Migration Exception: ", ex);
        } catch (LiquibaseException ex) {
            LOGGER.log(Level.SEVERE, "DB Migration Exception: ", ex);
            throw new BasicException("DB Migration Exception: ", ex);
        }
    }
}
