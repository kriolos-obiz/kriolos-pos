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

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that the entire Liquibase master changelog (including {@code v5.1.0}, {@code v5.2.0},
 * and {@code v5.3.0}) validates and executes cleanly on real SQLite.
 */
@DisplayName("SQLite Full Liquibase Master Migration Contract Tests (KP-232)")
class SqliteSchemaMigrationTest {

    @Test
    @DisplayName("Full Liquibase master changelog applies cleanly on SQLite and enforces unique indexes")
    void fullLiquibaseMasterAppliesCleanlyOnSqlite() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DBMigrator.execDBMigration(conn);

            // Verify v5.1.0, v5.2.0, and v5.3.0 tables exist and accept inserts
            Timestamp now = Timestamp.from(Instant.parse("2026-12-02T01:45:00Z"));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO doc_series (id, doc_type, code, name, created_at, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "sqlite-ser-1");
                ps.setString(2, "sale.simplified");
                ps.setString(3, "2026A");
                ps.setString(4, "SQLite Series");
                ps.setTimestamp(5, now);
                ps.setTimestamp(6, now);
                ps.executeUpdate();
            }

            // Unique index uq_doc_series_scope_code enforces uniqueness on SQLite
            assertThrows(SQLException.class, () -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO doc_series (id, doc_type, code, name, created_at, updated_at) "
                                + "VALUES (?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, "sqlite-ser-dup");
                    ps.setString(2, "sale.simplified");
                    ps.setString(3, "2026A");
                    ps.setString(4, "Duplicate SQLite Series");
                    ps.setTimestamp(5, now);
                    ps.setTimestamp(6, now);
                    ps.executeUpdate();
                }
            });

            // Verify pos_journal accepts append-only insert on SQLite
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO pos_journal (event_id, event_type, occurred_at, user_id, terminal_id, "
                            + "payload_json, prev_hash, entry_hash) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "sqlite-evt-1");
                ps.setString(2, "Sales.OrderCompleted");
                ps.setTimestamp(3, now);
                ps.setString(4, "user-1");
                ps.setString(5, "POS-01");
                ps.setString(6, "{}");
                ps.setString(7, "GENESIS");
                ps.setString(8, "hash-1");
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM pos_journal");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }
    }
}
