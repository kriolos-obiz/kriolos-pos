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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Liquibase migration contract tests for KP-223 ({@code db-changelog-v5_2_0.xml}):
 * {@code doc_series} and {@code ticket_references}.
 */
@DisplayName("Document Number Series Liquibase v5.2.0 Migration Contract Tests (KP-223)")
class DocumentSeriesSchemaMigrationTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("doc_series table has all required columns, defaults, active toggle, and scope uniqueness")
    void docSeriesColumnsDefaultsAndUniqueConstraint() throws Exception {
        try (Connection conn = openConnection()) {
            Set<String> cols = getColumns(conn, "doc_series");
            assertTrue(cols.contains("id"));
            assertTrue(cols.contains("company_id"));
            assertTrue(cols.contains("store_id"));
            assertTrue(cols.contains("terminal_id"));
            assertTrue(cols.contains("locale_code"));
            assertTrue(cols.contains("doc_type"));
            assertTrue(cols.contains("code"));
            assertTrue(cols.contains("name"));
            assertTrue(cols.contains("prefix_template"));
            assertTrue(cols.contains("suffix_template"));
            assertTrue(cols.contains("separator_char"));
            assertTrue(cols.contains("padding_digits"));
            assertTrue(cols.contains("start_number"));
            assertTrue(cols.contains("end_number"));
            assertTrue(cols.contains("current_index"));
            assertTrue(cols.contains("increment_by"));
            assertTrue(cols.contains("reset_policy"));
            assertTrue(cols.contains("last_reset_date"));
            assertTrue(cols.contains("fiscal_certification_code"));
            assertTrue(cols.contains("registration_status"));
            assertTrue(cols.contains("registered_at"));
            assertTrue(cols.contains("is_gapless_mandatory"));
            assertTrue(cols.contains("requires_crypto_hash"));
            assertTrue(cols.contains("start_date"));
            assertTrue(cols.contains("end_date"));
            assertTrue(cols.contains("active"));
            assertTrue(cols.contains("created_at"));
            assertTrue(cols.contains("updated_at"));

            Timestamp now = Timestamp.from(Instant.parse("2026-12-01T23:55:00Z"));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO doc_series (id, doc_type, code, name, created_at, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "ser-1");
                ps.setString(2, "sale.invoice");
                ps.setString(3, "2026A");
                ps.setString(4, "Main Invoice Series");
                ps.setTimestamp(5, now);
                ps.setTimestamp(6, now);
                ps.executeUpdate();
            }

            // Verify defaults
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT company_id, store_id, terminal_id, locale_code, separator_char, padding_digits, "
                            + "start_number, current_index, increment_by, reset_policy, registration_status, "
                            + "is_gapless_mandatory, requires_crypto_hash, active "
                            + "FROM doc_series WHERE id = ?")) {
                ps.setString(1, "ser-1");
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("DEFAULT", rs.getString("company_id"));
                    assertEquals("ALL", rs.getString("store_id"));
                    assertEquals("ALL", rs.getString("terminal_id"));
                    assertEquals("default", rs.getString("locale_code"));
                    assertEquals("/", rs.getString("separator_char"));
                    assertEquals(6, rs.getInt("padding_digits"));
                    assertEquals(1L, rs.getLong("start_number"));
                    assertEquals(0L, rs.getLong("current_index"));
                    assertEquals(1, rs.getInt("increment_by"));
                    assertEquals("NEVER", rs.getString("reset_policy"));
                    assertEquals("NOT_REQUIRED", rs.getString("registration_status"));
                    assertTrue(rs.getBoolean("is_gapless_mandatory"));
                    assertFalse(rs.getBoolean("requires_crypto_hash"));
                    assertTrue(rs.getBoolean("active"));
                }
            }

            // Verify duplicate (company_id, store_id, terminal_id, doc_type, code) is rejected
            assertThrows(SQLException.class, () -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO doc_series (id, doc_type, code, name, created_at, updated_at) "
                                + "VALUES (?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, "ser-dup");
                    ps.setString(2, "sale.invoice");
                    ps.setString(3, "2026A");
                    ps.setString(4, "Duplicate Series");
                    ps.setTimestamp(5, now);
                    ps.setTimestamp(6, now);
                    ps.executeUpdate();
                }
            });

            // Verify same code in a more specific store scope is allowed
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO doc_series (id, store_id, locale_code, doc_type, code, name, registration_status, created_at, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "ser-store-1");
                ps.setString(2, "STORE-LISBON");
                ps.setString(3, "pt-PT");
                ps.setString(4, "sale.invoice");
                ps.setString(5, "2026A");
                ps.setString(6, "Lisbon Invoice Series");
                ps.setString(7, "PENDING_REGISTRATION");
                ps.setTimestamp(8, now);
                ps.setTimestamp(9, now);
                ps.executeUpdate();
            }

            // Verify active = false toggle works cleanly
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE doc_series SET active = FALSE, updated_at = ? WHERE id = ?")) {
                ps.setTimestamp(1, now);
                ps.setString(2, "ser-1");
                assertEquals(1, ps.executeUpdate());
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT active FROM doc_series WHERE id = ?")) {
                ps.setString(1, "ser-1");
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertFalse(rs.getBoolean("active"));
                }
            }
        }
    }

    @Test
    @DisplayName("ticket_references links a paid invoice to multiple originating Ticket Preview documents and enforces FK")
    void ticketReferencesLinksPreviewToInvoiceAndEnforcesForeignKey() throws Exception {
        try (Connection conn = openConnection()) {
            Set<String> cols = getColumns(conn, "ticket_references");
            assertTrue(cols.contains("id"));
            assertTrue(cols.contains("ticket_id"));
            assertTrue(cols.contains("ref_ticket_id"));
            assertTrue(cols.contains("ref_doc_type"));
            assertTrue(cols.contains("ref_doc_number"));
            assertTrue(cols.contains("ref_doc_date"));
            assertTrue(cols.contains("relation_type"));
            assertTrue(cols.contains("created_at"));

            Timestamp now = Timestamp.from(Instant.parse("2026-12-01T23:55:00Z"));

            // FK rejects reference to non-existent ticket
            assertThrows(SQLException.class, () -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO ticket_references (id, ticket_id, ref_doc_type, ref_doc_number, created_at) "
                                + "VALUES (?, ?, ?, ?, ?)")) {
                    ps.setString(1, "ref-orphan");
                    ps.setString(2, "non-existent-ticket");
                    ps.setString(3, "sale.ticket_preview");
                    ps.setString(4, "CM 2026/000014");
                    ps.setTimestamp(5, now);
                    ps.executeUpdate();
                }
            });

            // Seed minimal ticket graph (role -> person -> closedcash -> receipt -> invoice ticket)
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO roles (id, name, permissions) VALUES (?, ?, ?)")) {
                ps.setString(1, "role-1");
                ps.setString(2, "Admin");
                ps.setBytes(3, new byte[0]);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO people (id, name, role, visible) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, "person-1");
                ps.setString(2, "Cashier");
                ps.setString(3, "role-1");
                ps.setBoolean(4, true);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO closedcash (money, host, hostsequence, datestart) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, "cash-1");
                ps.setString(2, "POS-01");
                ps.setInt(3, 1);
                ps.setTimestamp(4, now);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO receipts (id, money, datenew) VALUES (?, ?, ?)")) {
                ps.setString(1, "inv-1");
                ps.setString(2, "cash-1");
                ps.setTimestamp(3, now);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO tickets (id, tickettype, ticketid, person, status, doc_type, doc_number) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "inv-1");
                ps.setInt(2, 0);
                ps.setInt(3, 1);
                ps.setString(4, "person-1");
                ps.setInt(5, 0);
                ps.setString(6, "sale.simplified");
                ps.setString(7, "FS 2026/000001");
                ps.executeUpdate();
            }

            // Link two Ticket Preview documents (e.g. Consulta de Mesa printouts) to the paid invoice
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO ticket_references (id, ticket_id, ref_ticket_id, ref_doc_type, ref_doc_number, ref_doc_date, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "ref-1");
                ps.setString(2, "inv-1");
                ps.setString(3, "preview-1");
                ps.setString(4, "sale.ticket_preview");
                ps.setString(5, "CM 2026/000014");
                ps.setTimestamp(6, now);
                ps.setTimestamp(7, now);
                ps.executeUpdate();

                ps.setString(1, "ref-2");
                ps.setString(2, "inv-1");
                ps.setString(3, "preview-2");
                ps.setString(4, "sale.ticket_preview");
                ps.setString(5, "CM 2026/000015");
                ps.setTimestamp(6, now);
                ps.setTimestamp(7, now);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*), MIN(relation_type) FROM ticket_references WHERE ticket_id = ?")) {
                ps.setString(1, "inv-1");
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(2, rs.getInt(1));
                    assertEquals("ORIGINATING_DOC", rs.getString(2));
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
