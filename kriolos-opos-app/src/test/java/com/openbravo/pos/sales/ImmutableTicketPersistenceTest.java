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
package com.openbravo.pos.sales;

import com.openbravo.data.loader.Session;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.payment.PaymentInfoCash;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TicketTaxInfo;
import com.openbravo.pos.ticket.UserInfo;
import com.openbravo.pos.ticket.security.TicketSecurityRecord;
import com.openbravo.pos.ticket.security.WormSha256SecurityProvider;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end H2 persistence & master-data mutation-resistance test for KP-218.
 */
@DisplayName("Immutable Ticket Persistence & Mutation-Resistance Tests (KP-218)")
class ImmutableTicketPersistenceTest {

    @Test
    @DisplayName("Saved ticket remains 100% immutable after mutating products, taxes, customers, and people; chains prev_hash; supports legacy fallback")
    void savedTicketResistsMasterDataMutationsAndChainsHashes() throws Exception {
        String url = "jdbc:h2:mem:kp218_test_" + System.nanoTime()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

        // 1. Apply full Liquibase master changelog (including v5.1.0)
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

        Instant t1Time = Instant.parse("2026-12-01T20:00:00Z");
        Instant t2Time = Instant.parse("2026-12-01T20:05:00Z");

        // 2. Seed master tables
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            seedMasterData(conn, t1Time);
        }

        // 3. Initialize DataLogicSales against H2 Session
        Session session = new Session(url, "sa", "");
        DataLogicSales dlSales = new DataLogicSales();
        dlSales.init(session);

        TaxInfo taxStd15 = new TaxInfo("tax-std-15", "IVA Standard 15%", "tcat-std", null, null, 0.15, false, 1);
        TaxInfo taxExempt0 = new TaxInfo("tax-exempt-0", "IVA Exempt 0%", "tcat-exempt", null, null, 0.00, false, 2);

        CustomerInfoExt customer = new CustomerInfoExt("cust-1");
        customer.setSearchkey("C001");
        customer.setTaxid("NIF-255001122");
        customer.setName("Acme Lda");
        customer.setTaxCustCategoryID("ctcat-std");
        customer.setAddress("Av. Amilcar Cabral 10");
        customer.setCity("Praia");
        customer.setCountry("CV");
        customer.setEmail("billing@acme.cv");
        customer.setPhone("+238-2610000");
        customer.setisVIP(true);
        customer.setDiscount(0.05);

        TicketInfo ticket1 = new TicketInfo();
        ticket1.setId("tkt-worm-1");
        ticket1.setTicketId(1001);
        ticket1.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket1.setDate(Date.from(t1Time));
        ticket1.setFinalizedAt(t1Time);
        ticket1.setActiveCash("cash-1");
        ticket1.setHost("POS-01");
        ticket1.setUser(new UserInfo("person-1", "Maria Silva"));
        ticket1.setCustomer(customer);
        ticket1.setCurrencyCode("CVE");
        ticket1.setDocSeriesId("SER-FS-2026");
        ticket1.setDocType("sale.simplified");
        ticket1.setDocNumber("FS 2026/001001");

        Properties p1 = new Properties();
        p1.setProperty("product.name", "Arabica Coffee");
        p1.setProperty("product.reference", "REF-COF");
        p1.setProperty("product.code", "5601001");
        p1.setProperty("product.price.buy", "25.00");
        p1.setProperty("product.categoryid", "cat-bev");
        p1.setProperty("product.service", "true"); // avoid stockcurrent dependency in this test
        ticket1.addLine(new TicketLineInfo("prod-1", 2.0, 50.00, taxStd15, p1));

        Properties p2 = new Properties();
        p2.setProperty("product.name", "Mineral Water");
        p2.setProperty("product.reference", "REF-WAT");
        p2.setProperty("product.code", "5601002");
        p2.setProperty("product.price.buy", "10.00");
        p2.setProperty("product.categoryid", "cat-bev");
        p2.setProperty("product.service", "true");
        ticket1.addLine(new TicketLineInfo("prod-2", 1.0, 20.00, taxExempt0, p2));

        TicketTaxInfo tti1 = new TicketTaxInfo(taxStd15);
        tti1.add(100.00);
        TicketTaxInfo tti2 = new TicketTaxInfo(taxExempt0);
        tti2.add(20.00);
        ticket1.setTaxes(List.of(tti1, tti2));
        ticket1.setPayments(List.of(new PaymentInfoCash(135.00, 150.00)));

        // Save Ticket #1
        dlSales.saveTicket(new SaveTicketCommand(ticket1, "loc-0"));

        // 4. MUTATE ALL LIVE MASTER TABLES (simulate post-sale edits)
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE products SET name = 'MUTATED PRODUCT', pricebuy = 999.0, pricesell = 999.0 WHERE id = 'prod-1'")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE taxes SET name = 'MUTATED VAT 25%', rate = 0.25 WHERE id = 'tax-std-15'")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE customers SET name = 'MUTATED CORP', taxid = 'NIF-999999999' WHERE id = 'cust-1'")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE people SET name = 'MUTATED CASHIER' WHERE id = 'person-1'")) {
                ps.executeUpdate();
            }
        }

        // 5. Reload Ticket #1 and assert 100% immutability
        TicketInfo reloaded = dlSales.loadTicket(TicketInfo.RECEIPT_NORMAL, 1001);
        assertNotNull(reloaded);
        assertEquals("tkt-worm-1", reloaded.getId());
        assertEquals("Maria Silva", reloaded.getUser().getName(), "Cashier name must come from tickets.person_name");
        assertEquals("POS-01", reloaded.getHost());
        assertEquals("CVE", reloaded.getCurrencyCode());
        assertEquals("SER-FS-2026", reloaded.getDocSeriesId());
        assertEquals("FS 2026/001001", reloaded.getDocNumber());
        assertEquals(t1Time, reloaded.getFinalizedAt());

        assertNotNull(reloaded.getCustomer());
        assertEquals("Acme Lda", reloaded.getCustomer().getName(), "Customer name must come from ticketcustomers");
        assertEquals("NIF-255001122", reloaded.getCustomer().getTaxid(), "Customer NIF must come from ticketcustomers");

        assertEquals(2, reloaded.getLines().size());
        TicketLineInfo reloadedLine1 = reloaded.getLines().get(0);
        assertEquals("Arabica Coffee", reloadedLine1.getProductName());
        assertEquals(50.00, reloadedLine1.getPrice(), 0.0001);
        assertEquals("IVA Standard 15%", reloadedLine1.getTaxInfo().getName(), "Tax name must come from ticketlines snapshot");
        assertEquals(0.15, reloadedLine1.getTaxInfo().getRate(), 0.000001, "Tax rate must come from ticketlines snapshot");
        assertEquals(15.00, reloadedLine1.getTax(), 0.0001);

        assertNotNull(reloaded.getTaxes());
        assertEquals(2, reloaded.getTaxes().size());
        TicketTaxInfo reloadedStdTax = reloaded.getTaxes().stream()
                .filter(t -> "tax-std-15".equals(t.getTaxInfo().getId())).findFirst().orElseThrow();
        assertEquals(0.15, reloadedStdTax.getTaxRate(), 0.000001);
        assertEquals(1, reloadedStdTax.getLineCount());
        assertEquals(100.00, reloadedStdTax.getSubTotal(), 0.0001);
        assertEquals(15.00, reloadedStdTax.getTax(), 0.0001);
        assertEquals(115.00, reloadedStdTax.getTotal(), 0.0001);
        assertEquals("Standard VAT", reloadedStdTax.getTaxCategoryName());

        // Verify ticketsecurity record on Ticket #1
        assertEquals(1, reloaded.getSecurityRecords().size());
        TicketSecurityRecord sec1 = reloaded.getSecurityRecords().get(0);
        assertEquals(WormSha256SecurityProvider.REGION_GLOBAL, sec1.regionCode());
        assertEquals(WormSha256SecurityProvider.SCHEME_WORM_SHA256, sec1.scheme());
        assertEquals(WormSha256SecurityProvider.GENESIS_HASH, sec1.prevHash());
        assertEquals(64, sec1.hashValue().length());

        // Verify legacy taxlines dual-write
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM taxlines WHERE receipt = ?")) {
            ps.setString(1, "tkt-worm-1");
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(2, rs.getInt(1), "Dual-write to legacy taxlines must persist 2 rows");
            }
        }

        // 6. Save Ticket #2 and verify prev_hash chains to Ticket #1's hash_value
        TicketInfo ticket2 = new TicketInfo();
        ticket2.setId("tkt-worm-2");
        ticket2.setTicketId(1002);
        ticket2.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket2.setDate(Date.from(t2Time));
        ticket2.setFinalizedAt(t2Time);
        ticket2.setActiveCash("cash-1");
        ticket2.setHost("POS-01");
        ticket2.setUser(new UserInfo("person-1", "Maria Silva"));
        ticket2.addLine(new TicketLineInfo("prod-2", 1.0, 20.00, taxExempt0, p2));
        ticket2.setPayments(List.of(new PaymentInfoCash(20.00, 20.00)));

        dlSales.saveTicket(new SaveTicketCommand(ticket2, "loc-0"));
        TicketInfo reloaded2 = dlSales.loadTicket(TicketInfo.RECEIPT_NORMAL, 1002);
        assertEquals(1, reloaded2.getSecurityRecords().size());
        assertEquals(sec1.hashValue(), reloaded2.getSecurityRecords().get(0).prevHash(),
                "Ticket #2 must chain prev_hash to Ticket #1's WORM_SHA256 hash");

        // 7. Legacy pre-v5.1.0 ticket fallback (NULL snapshot columns, no ticketcustomers/tickettaxes)
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO receipts (id, money, datenew) VALUES (?, ?, ?)")) {
                ps.setString(1, "tkt-legacy-1");
                ps.setString(2, "cash-1");
                ps.setTimestamp(3, Timestamp.from(t1Time));
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO tickets (id, tickettype, ticketid, person, customer, status) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "tkt-legacy-1");
                ps.setInt(2, 0);
                ps.setInt(3, 999);
                ps.setString(4, "person-1");
                ps.setString(5, "cust-1");
                ps.setInt(6, 0);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO ticketlines (ticket, line, product, units, price, taxid) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "tkt-legacy-1");
                ps.setInt(2, 0);
                ps.setString(3, "prod-1");
                ps.setDouble(4, 1.0);
                ps.setDouble(5, 10.0);
                ps.setString(6, "tax-std-15");
                ps.executeUpdate();
            }
        }

        TicketInfo legacyReloaded = dlSales.loadTicket(TicketInfo.RECEIPT_NORMAL, 999);
        assertNotNull(legacyReloaded);
        assertEquals("MUTATED CASHIER", legacyReloaded.getUser().getName(),
                "Legacy ticket with NULL person_name must fall back to people.name");
        assertEquals("MUTATED CORP", legacyReloaded.getCustomer().getName(),
                "Legacy ticket without ticketcustomers row must fall back to customers");
        assertEquals(0.25, legacyReloaded.getLines().get(0).getTaxInfo().getRate(), 0.000001,
                "Legacy line with NULL tax_rate must fall back to live taxes.rate");

        session.close();
    }

    private static void seedMasterData(Connection conn, Instant now) throws Exception {
        Timestamp ts = Timestamp.from(now);
        exec(conn, "INSERT INTO roles (id, name, permissions) VALUES ('role-1', 'Admin', X'')");
        exec(conn, "INSERT INTO people (id, name, role, visible) VALUES ('person-1', 'Maria Silva', 'role-1', TRUE)");
        exec(conn, "INSERT INTO locations (id, name) VALUES ('loc-0', 'Main Store')");
        exec(conn, "INSERT INTO categories (id, name) VALUES ('cat-bev', 'Beverages')");
        exec(conn, "INSERT INTO taxcategories (id, name) VALUES ('tcat-std', 'Standard VAT')");
        exec(conn, "INSERT INTO taxcategories (id, name) VALUES ('tcat-exempt', 'Exempt VAT')");
        exec(conn, "INSERT INTO taxcustcategories (id, name) VALUES ('ctcat-std', 'Standard Customer')");
        exec(conn, "INSERT INTO taxes (id, name, category, rate, ratecascade, rateorder) VALUES ('tax-std-15', 'IVA Standard 15%', 'tcat-std', 0.15, FALSE, 1)");
        exec(conn, "INSERT INTO taxes (id, name, category, rate, ratecascade, rateorder) VALUES ('tax-exempt-0', 'IVA Exempt 0%', 'tcat-exempt', 0.00, FALSE, 2)");
        exec(conn, "INSERT INTO products (id, reference, code, name, pricebuy, pricesell, category, taxcat, isservice) "
                + "VALUES ('prod-1', 'REF-COF', '5601001', 'Arabica Coffee', 25.00, 50.00, 'cat-bev', 'tcat-std', TRUE)");
        exec(conn, "INSERT INTO products (id, reference, code, name, pricebuy, pricesell, category, taxcat, isservice) "
                + "VALUES ('prod-2', 'REF-WAT', '5601002', 'Mineral Water', 10.00, 20.00, 'cat-bev', 'tcat-exempt', TRUE)");
        exec(conn, "INSERT INTO customers (id, searchkey, taxid, name, taxcategory, visible, isvip, discount) "
                + "VALUES ('cust-1', 'C001', 'NIF-255001122', 'Acme Lda', 'ctcat-std', TRUE, TRUE, 0.05)");
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO closedcash (money, host, hostsequence, datestart) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, "cash-1");
            ps.setString(2, "POS-01");
            ps.setInt(3, 1);
            ps.setTimestamp(4, ts);
            ps.executeUpdate();
        }
    }

    private static void exec(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }
}
