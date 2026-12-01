/*
 * Copyright (C) 2026 KriolOS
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
import com.openbravo.data.loader.Session;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Shared JUnit 5 base test class provisioning an isolated in-memory H2 database whose schema
 * is migrated exclusively by Liquibase ({@link DBMigrator}).
 * <p>
 * To keep the multi-module test suite fast, Liquibase executes once per JVM against an
 * internal H2 template database and its generated DDL ({@code SCRIPT NODATA}) is replayed
 * into each test's isolated H2 instance in milliseconds. Subclasses that require the full
 * {@code v4_5__LOAD} seed dataset may override {@link #includeSeedData()} to return {@code true}.
 */
public abstract class AbstractLiquibaseDatabaseTest {

    private static final String H2_USER = "sa";
    private static final String H2_PASS = "";
    private static volatile List<String> cachedSchemaDdl;

    private String currentJdbcUrl;
    private Session currentSession;

    /**
     * Override to return {@code true} if the test requires Liquibase seed rows
     * ({@code v4_5__LOAD}) in addition to the full schema. Default is {@code false}
     * (empty tables with all production Liquibase columns, PKs, FKs, and indexes).
     */
    protected boolean includeSeedData() {
        return false;
    }

    @BeforeEach
    void setUpLiquibaseDatabase() throws Exception {
        String dbName = "kp_lb_" + UUID.randomUUID().toString().replace("-", "");
        this.currentJdbcUrl = "jdbc:h2:mem:" + dbName
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

        if (includeSeedData()) {
            try (Connection conn = openConnection()) {
                DBMigrator.execDBMigration(conn);
            }
        } else {
            List<String> ddl = getOrBuildSchemaDdl();
            try (Connection conn = openConnection();
                 Statement st = conn.createStatement()) {
                for (String stmt : ddl) {
                    st.execute(stmt);
                }
            }
        }
        this.currentSession = new Session(this.currentJdbcUrl, H2_USER, H2_PASS);
    }

    @AfterEach
    void tearDownLiquibaseDatabase() {
        if (this.currentSession != null) {
            try {
                this.currentSession.close();
            } catch (SQLException ignored) {
                // Best-effort session close
            }
            this.currentSession = null;
        }
        if (this.currentJdbcUrl != null) {
            try (Connection conn = DriverManager.getConnection(this.currentJdbcUrl, H2_USER, H2_PASS);
                 Statement st = conn.createStatement()) {
                st.execute("SHUTDOWN");
            } catch (SQLException ignored) {
                // Best-effort memory release
            }
            this.currentJdbcUrl = null;
        }
    }

    /**
     * Returns the active {@link Session} connected to this test's isolated Liquibase-migrated DB.
     */
    protected final Session session() {
        return this.currentSession;
    }

    /**
     * Returns the JDBC URL of this test's isolated H2 database.
     */
    protected final String jdbcUrl() {
        return this.currentJdbcUrl;
    }

    /**
     * Opens a new JDBC {@link Connection} to this test's isolated H2 database.
     */
    protected final Connection openConnection() throws SQLException {
        return DriverManager.getConnection(this.currentJdbcUrl, H2_USER, H2_PASS);
    }

    /**
     * Convenience helper for executing a DML/SQL statement against this test's isolated DB.
     */
    protected final void execSql(String sql) throws SQLException {
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    /**
     * Runs full Liquibase migration against any caller-supplied JDBC connection.
     */
    public static void migrateSchema(Connection conn) throws BasicException {
        DBMigrator.execDBMigration(conn);
    }

    private static List<String> getOrBuildSchemaDdl() throws Exception {
        List<String> local = cachedSchemaDdl;
        if (local != null) {
            return local;
        }
        synchronized (AbstractLiquibaseDatabaseTest.class) {
            if (cachedSchemaDdl != null) {
                return cachedSchemaDdl;
            }
            String templateUrl = "jdbc:h2:mem:kp_lb_template_" + System.nanoTime()
                    + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
            try (Connection migConn = DriverManager.getConnection(templateUrl, H2_USER, H2_PASS)) {
                DBMigrator.execDBMigration(migConn);
            }
            List<String> statements = new ArrayList<>();
            try (Connection conn = DriverManager.getConnection(templateUrl, H2_USER, H2_PASS);
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SCRIPT NODATA")) {
                while (rs.next()) {
                    String line = rs.getString(1);
                    if (line == null || line.isBlank()) {
                        continue;
                    }
                    String trimmed = line.trim();
                    if (trimmed.startsWith("CREATE USER ")
                            || trimmed.startsWith("SET DB_CLOSE_DELAY")
                            || trimmed.startsWith("--")) {
                        continue;
                    }
                    statements.add(trimmed);
                }
            }
            try (Connection conn = DriverManager.getConnection(templateUrl, H2_USER, H2_PASS);
                 Statement st = conn.createStatement()) {
                st.execute("SHUTDOWN");
            } catch (SQLException ignored) {
                // Best-effort cleanup of template DB
            }
            cachedSchemaDdl = List.copyOf(statements);
            return cachedSchemaDdl;
        }
    }
}
