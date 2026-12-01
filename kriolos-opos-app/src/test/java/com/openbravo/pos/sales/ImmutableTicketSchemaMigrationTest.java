package com.openbravo.pos.sales;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Liquibase migration contract test for KP-216 ({@code db-changelog-v5_1_0.xml}).
 */
@DisplayName("Immutable Ticket Liquibase v5.1.0 Migration Contract Tests (KP-216)")
class ImmutableTicketSchemaMigrationTest {

    @Test
    @DisplayName("Full Liquibase master changelog applies v5.1.0 ticket* tables, constraints, and round-trip inserts")
    void liquibaseMasterAppliesV510AndSupportsImmutableTicketGraph() throws Exception {
        String url = "jdbc:h2:mem:kp216_test_" + System.nanoTime() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection migConn = DriverManager.getConnection(url, "sa", "")) {
            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(migConn));
            try (Liquibase liquibase = new Liquibase(
                    "pos_liquidbase/db-changelog-master.xml",
                    new ClassLoaderResourceAccessor(),
                    database)) {
                liquibase.update("pos-database-update");
            }
        }

        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            // 1. Verify all new columns on tickets & ticketlines and new tables exist
            Set<String> ticketCols = getColumns(conn, "tickets");
            assertTrue(ticketCols.contains("subtotal"));
            assertTrue(ticketCols.contains("tax_total"));
            assertTrue(ticketCols.contains("total"));
            assertTrue(ticketCols.contains("doc_series_id"));
            assertTrue(ticketCols.contains("doc_number"));
            assertTrue(ticketCols.contains("parent_ticket_id"));

            Set<String> lineCols = getColumns(conn, "ticketlines");
            assertTrue(lineCols.contains("product_name"));
            assertTrue(lineCols.contains("product_pricebuy"));
            assertTrue(lineCols.contains("tax_name"));
            assertTrue(lineCols.contains("tax_rate"));
            assertTrue(lineCols.contains("line_subtotal"));
            assertTrue(lineCols.contains("line_tax"));
            assertTrue(lineCols.contains("line_total"));

            Set<String> taxCols = getColumns(conn, "tickettaxes");
            assertTrue(taxCols.contains("tax_rate"));
            assertTrue(taxCols.contains("line_count"));
            assertTrue(taxCols.contains("base"));
            assertTrue(taxCols.contains("amount"));
            assertTrue(taxCols.contains("total"));

            Set<String> custCols = getColumns(conn, "ticketcustomers");
            assertTrue(custCols.contains("ticket"));
            assertTrue(custCols.contains("taxid"));
            assertTrue(custCols.contains("name"));

            Set<String> secCols = getColumns(conn, "ticketsecurity");
            assertTrue(secCols.contains("region_code"));
            assertTrue(secCols.contains("scheme"));
            assertTrue(secCols.contains("hash_value"));
            assertTrue(secCols.contains("prev_hash"));
            assertTrue(secCols.contains("metadata_json"));

            // 2. Insert a full immutable ticket graph (roles -> people -> closedcash -> receipts -> tickets -> ticketcustomers / tickettaxes / ticketsecurity)
            Timestamp now = Timestamp.from(Instant.parse("2026-12-01T20:00:00Z"));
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
                ps.setString(2, "Administrator");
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
                ps.setString(1, "tkt-uuid-1");
                ps.setString(2, "cash-1");
                ps.setTimestamp(3, now);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO tickets (id, tickettype, ticketid, person, status, money, datenew, host, person_name, "
                            + "subtotal, tax_total, discount_total, total, articles_count, currency_code, "
                            + "doc_series_id, doc_type, doc_number, finalized_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "tkt-uuid-1");
                ps.setInt(2, 0);
                ps.setInt(3, 1001);
                ps.setString(4, "person-1");
                ps.setInt(5, 0);
                ps.setString(6, "cash-1");
                ps.setTimestamp(7, now);
                ps.setString(8, "POS-01");
                ps.setString(9, "Administrator");
                ps.setBigDecimal(10, new BigDecimal("170.0000"));
                ps.setBigDecimal(11, new BigDecimal("18.0000"));
                ps.setBigDecimal(12, new BigDecimal("0.0000"));
                ps.setBigDecimal(13, new BigDecimal("188.0000"));
                ps.setBigDecimal(14, new BigDecimal("6.0000"));
                ps.setString(15, "CVE");
                ps.setString(16, "SER-FS-2026");
                ps.setString(17, "sale.simplified");
                ps.setString(18, "FS 2026/001001");
                ps.setTimestamp(19, now);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO tickettaxes (id, ticket, taxid, tax_name, tax_category_id, tax_category_name, "
                            + "tax_rate, rate_cascade, rate_order, line_count, base, amount, total) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "tt-1");
                ps.setString(2, "tkt-uuid-1");
                ps.setString(3, "tax-std-15");
                ps.setString(4, "IVA Standard 15%");
                ps.setString(5, "cat-std");
                ps.setString(6, "Standard");
                ps.setBigDecimal(7, new BigDecimal("0.150000"));
                ps.setBoolean(8, false);
                ps.setInt(9, 1);
                ps.setInt(10, 2);
                ps.setBigDecimal(11, new BigDecimal("100.0000"));
                ps.setBigDecimal(12, new BigDecimal("15.0000"));
                ps.setBigDecimal(13, new BigDecimal("115.0000"));
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO ticketcustomers (ticket, customer_id, searchkey, taxid, name, city, country) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "tkt-uuid-1");
                ps.setString(2, "cust-1");
                ps.setString(3, "CUST001");
                ps.setString(4, "NIF123456789");
                ps.setString(5, "Acme Retail Lda");
                ps.setString(6, "Praia");
                ps.setString(7, "CV");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO ticketsecurity (id, ticket, region_code, scheme, algorithm, hash_value, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "sec-1");
                ps.setString(2, "tkt-uuid-1");
                ps.setString(3, "GLOBAL");
                ps.setString(4, "WORM_SHA256");
                ps.setString(5, "SHA-256");
                ps.setString(6, "a".repeat(64));
                ps.setTimestamp(7, now);
                ps.executeUpdate();
            }

            // 3. Verify unique constraint (ticket, scheme) on ticketsecurity
            assertThrows(SQLException.class, () -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO ticketsecurity (id, ticket, region_code, scheme, algorithm, hash_value, created_at) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, "sec-dup");
                    ps.setString(2, "tkt-uuid-1");
                    ps.setString(3, "GLOBAL");
                    ps.setString(4, "WORM_SHA256");
                    ps.setString(5, "SHA-256");
                    ps.setString(6, "b".repeat(64));
                    ps.setTimestamp(7, now);
                    ps.executeUpdate();
                }
            });

            // 4. Verify second distinct regional scheme on the same ticket succeeds
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO ticketsecurity (id, ticket, region_code, scheme, algorithm, hash_value, metadata_json, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "sec-2");
                ps.setString(2, "tkt-uuid-1");
                ps.setString(3, "CV");
                ps.setString(4, "CV_EFATURA");
                ps.setString(5, "SHA256withRSA");
                ps.setString(6, "sig-base64-placeholder");
                ps.setString(7, "{\"iud\":\"CV2026000001\"}");
                ps.setTimestamp(8, now);
                assertEquals(1, ps.executeUpdate());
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
