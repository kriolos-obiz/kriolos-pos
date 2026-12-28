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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Liquibase migration contract test for KP-228 ({@code db-changelog-v5_3_0.xml}: {@code pos_journal}).
 */
@DisplayName("Audit Journal Liquibase v5.3.0 Migration Contract Tests (KP-228)")
class AuditJournalSchemaMigrationTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("pos_journal table has all required columns, default store_id, and supports append-only inserts")
    void posJournalColumnsDefaultsAndInsert() throws Exception {
        try (Connection conn = openConnection()) {
            Set<String> cols = getColumns(conn, "pos_journal");
            assertTrue(cols.contains("event_id"));
            assertTrue(cols.contains("event_type"));
            assertTrue(cols.contains("occurred_at"));
            assertTrue(cols.contains("user_id"));
            assertTrue(cols.contains("terminal_id"));
            assertTrue(cols.contains("store_id"));
            assertTrue(cols.contains("entity_id"));
            assertTrue(cols.contains("payload_json"));
            assertTrue(cols.contains("prev_hash"));
            assertTrue(cols.contains("entry_hash"));

            Timestamp now = Timestamp.from(Instant.parse("2026-12-02T00:55:00Z"));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO pos_journal (event_id, event_type, occurred_at, user_id, terminal_id, "
                            + "entity_id, payload_json, prev_hash, entry_hash) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "evt-1");
                ps.setString(2, "Sales.OrderCompleted");
                ps.setTimestamp(3, now);
                ps.setString(4, "user-1");
                ps.setString(5, "POS-01");
                ps.setString(6, "tkt-1");
                ps.setString(7, "{\"orderId\":\"tkt-1\",\"grandTotal\":45.00}");
                ps.setString(8, "GENESIS");
                ps.setString(9, "sha256-sample-hash");
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT store_id, event_type, payload_json, entry_hash FROM pos_journal WHERE event_id = ?")) {
                ps.setString(1, "evt-1");
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("DEFAULT", rs.getString("store_id"));
                    assertEquals("Sales.OrderCompleted", rs.getString("event_type"));
                    assertEquals("{\"orderId\":\"tkt-1\",\"grandTotal\":45.00}", rs.getString("payload_json"));
                    assertEquals("sha256-sample-hash", rs.getString("entry_hash"));
                }
            }
        }
    }

    private static Set<String> getColumns(Connection conn, String tableName) throws SQLException {
        Set<String> cols = new HashSet<>();
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tableName, null)) {
            while (rs.next()) {
                cols.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
        }
        return cols;
    }
}
