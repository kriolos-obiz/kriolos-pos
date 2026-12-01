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
import com.openbravo.pos.data.DBMigrator;
import com.openbravo.pos.payment.PaymentInfoCash;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TicketTaxInfo;
import com.openbravo.pos.ticket.UserInfo;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 mutation-resistance contract test for KP-221:
 * verifies remaining customer, employee, category, closed-products, and chart reports
 * resist master-data mutations across products, categories, taxes, customers, and people.
 */
@DisplayName("Remaining Sales/Customer/Chart Reports Immutability Tests (KP-221)")
class RemainingReportsImmutabilityTest {

    @Test
    @DisplayName("Customer, employee, category, closed-products, and chart reports remain immutable after master edits")
    void remainingReportsResistAllMasterDataMutations() throws Exception {
        String url = "jdbc:h2:mem:kp221_test_" + System.nanoTime()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

        try (Connection migConn = DriverManager.getConnection(url, "sa", "")) {
            DBMigrator.execDBMigration(migConn);
        }

        Instant shiftStart = Instant.parse("2026-12-01T19:00:00Z");
        Instant saleTime = Instant.parse("2026-12-01T20:00:00Z");
        Instant shiftEnd = Instant.parse("2026-12-01T21:00:00Z");

        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            exec(conn, "INSERT INTO roles (id, name, permissions) VALUES ('role-1', 'Admin', X'')");
            exec(conn, "INSERT INTO people (id, name, role, visible) VALUES ('person-1', 'Maria Silva', 'role-1', TRUE)");
            exec(conn, "INSERT INTO locations (id, name) VALUES ('loc-0', 'Main Store')");
            exec(conn, "INSERT INTO categories (id, name) VALUES ('cat-bev', 'Beverages')");
            exec(conn, "INSERT INTO taxcategories (id, name) VALUES ('tcat-std', 'Standard VAT')");
            exec(conn, "INSERT INTO taxes (id, name, category, rate, ratecascade, rateorder) "
                    + "VALUES ('tax-std-15', 'IVA Standard 15%', 'tcat-std', 0.15, FALSE, 1)");
            exec(conn, "INSERT INTO products (id, reference, code, name, pricebuy, pricesell, category, taxcat, isservice) "
                    + "VALUES ('prod-1', 'REF-COF', '5601001', 'Arabica Coffee', 25.00, 50.00, 'cat-bev', 'tcat-std', TRUE)");
            exec(conn, "INSERT INTO customers (id, searchkey, taxid, name, visible, isvip) "
                    + "VALUES ('cust-1', 'C001', 'NIF-255001122', 'Acme Lda', TRUE, TRUE)");
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO closedcash (money, host, hostsequence, datestart, dateend) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, "cash-1");
                ps.setString(2, "POS-01");
                ps.setInt(3, 1);
                ps.setTimestamp(4, Timestamp.from(shiftStart));
                ps.setTimestamp(5, Timestamp.from(shiftEnd));
                ps.executeUpdate();
            }
        }

        Session session = new Session(url, "sa", "");
        DataLogicSales dlSales = new DataLogicSales();
        dlSales.init(session);

        CustomerInfoExt customer = new CustomerInfoExt("cust-1");
        customer.setSearchkey("C001");
        customer.setTaxid("NIF-255001122");
        customer.setName("Acme Lda");
        customer.setisVIP(true);

        TaxInfo taxStd15 = new TaxInfo("tax-std-15", "IVA Standard 15%", "tcat-std", null, null, 0.15, false, 1);
        TicketInfo ticket = new TicketInfo();
        ticket.setId("tkt-kp221-1");
        ticket.setTicketId(3001);
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setDate(Date.from(saleTime));
        ticket.setFinalizedAt(saleTime);
        ticket.setActiveCash("cash-1");
        ticket.setHost("POS-01");
        ticket.setUser(new UserInfo("person-1", "Maria Silva"));
        ticket.setCustomer(customer);

        Properties p1 = new Properties();
        p1.setProperty("product.name", "Arabica Coffee");
        p1.setProperty("product.reference", "REF-COF");
        p1.setProperty("product.code", "5601001");
        p1.setProperty("product.price.buy", "25.00");
        p1.setProperty("product.categoryid", "cat-bev");
        p1.setProperty("product.service", "true");
        ticket.addLine(new TicketLineInfo("prod-1", 2.0, 50.00, taxStd15, p1));

        TicketTaxInfo tti = new TicketTaxInfo(taxStd15);
        tti.add(100.00);
        ticket.setTaxes(List.of(tti));
        ticket.setPayments(List.of(new PaymentInfoCash(115.00, 115.00)));

        dlSales.saveTicket(new SaveTicketCommand(ticket, "loc-0"));

        // MUTATE ALL LIVE MASTER TABLES
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            exec(conn, "UPDATE products SET reference = 'MUT-REF', code = 'MUT-CODE', name = 'MUTATED COFFEE', pricebuy = 999.0, pricesell = 999.0 WHERE id = 'prod-1'");
            exec(conn, "UPDATE categories SET name = 'MUTATED CATEGORY' WHERE id = 'cat-bev'");
            exec(conn, "UPDATE taxes SET name = 'MUTATED VAT 25%', rate = 0.25 WHERE id = 'tax-std-15'");
            exec(conn, "UPDATE customers SET name = 'MUTATED CORP', taxid = 'NIF-999999999' WHERE id = 'cust-1'");
            exec(conn, "UPDATE people SET name = 'MUTATED CASHIER' WHERE id = 'person-1'");
        }

        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            // 1. customers_sales.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(ticketcustomers.NAME, customers.NAME) AS CNAME, "
                            + "COALESCE(ticketlines.PRODUCT_NAME, products.NAME) AS PNAME, "
                            + "SUM(COALESCE(ticketlines.LINE_SUBTOTAL, ticketlines.UNITS * ticketlines.PRICE)) AS TOTAL "
                            + "FROM receipts INNER JOIN tickets ON receipts.ID = tickets.ID "
                            + "INNER JOIN ticketlines ON tickets.ID = ticketlines.TICKET "
                            + "LEFT OUTER JOIN ticketcustomers ON ticketcustomers.TICKET = tickets.ID "
                            + "LEFT OUTER JOIN customers ON customers.ID = tickets.CUSTOMER "
                            + "LEFT OUTER JOIN products ON ticketlines.PRODUCT = products.ID "
                            + "WHERE COALESCE(ticketcustomers.NAME, customers.NAME) IS NOT NULL "
                            + "GROUP BY COALESCE(ticketcustomers.NAME, customers.NAME), COALESCE(ticketlines.PRODUCT_NAME, products.NAME)");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Acme Lda", rs.getString("CNAME"));
                assertEquals("Arabica Coffee", rs.getString("PNAME"));
                assertEquals(100.00, rs.getDouble("TOTAL"), 0.0001);
            }

            // 2. epm_performance.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(tickets.PERSON_NAME, people.NAME) AS NAME, "
                            + "SUM(COALESCE(ticketlines.LINE_SUBTOTAL, ticketlines.UNITS * ticketlines.PRICE)) AS TOTAL "
                            + "FROM receipts INNER JOIN tickets ON receipts.ID = tickets.ID "
                            + "INNER JOIN ticketlines ON tickets.ID = ticketlines.TICKET "
                            + "LEFT OUTER JOIN people ON people.ID = tickets.PERSON "
                            + "GROUP BY COALESCE(tickets.PERSON_NAME, people.NAME)");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Maria Silva", rs.getString("NAME"));
                assertEquals(100.00, rs.getDouble("TOTAL"), 0.0001);
            }

            // 3. sales_categorysales.bs & sales_chart_chartsales.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(ticketlines.PRODUCT_CATEGORY_ID, categories.ID) AS ID, "
                            + "COALESCE(ticketlines.PRODUCT_CATEGORY_NAME, categories.NAME) AS NAME, "
                            + "SUM(COALESCE(ticketlines.LINE_TAX, (ticketlines.PRICE * COALESCE(ticketlines.TAX_RATE, taxes.RATE)) * ticketlines.UNITS)) AS CATTAX, "
                            + "SUM(COALESCE(ticketlines.LINE_TOTAL, (ticketlines.PRICE * ticketlines.UNITS) + ((ticketlines.PRICE * COALESCE(ticketlines.TAX_RATE, taxes.RATE)) * ticketlines.UNITS))) AS CATTOTAL "
                            + "FROM ticketlines INNER JOIN tickets ON tickets.ID = ticketlines.TICKET "
                            + "INNER JOIN receipts ON tickets.ID = receipts.ID "
                            + "LEFT OUTER JOIN products ON products.ID = ticketlines.PRODUCT "
                            + "LEFT OUTER JOIN categories ON categories.ID = COALESCE(ticketlines.PRODUCT_CATEGORY_ID, products.CATEGORY) "
                            + "LEFT OUTER JOIN taxes ON taxes.ID = ticketlines.TAXID "
                            + "GROUP BY COALESCE(ticketlines.PRODUCT_CATEGORY_ID, categories.ID), COALESCE(ticketlines.PRODUCT_CATEGORY_NAME, categories.NAME)");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Beverages", rs.getString("NAME"));
                assertEquals(15.00, rs.getDouble("CATTAX"), 0.0001);
                assertEquals(115.00, rs.getDouble("CATTOTAL"), 0.0001);
            }

            // 4. sales_closedproducts_1.bs & sales_chart_top10sales.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(ticketlines.PRODUCT_NAME, products.NAME) AS NAME, "
                            + "COALESCE(ticketlines.PRODUCT_PRICEBUY, products.PRICEBUY) AS PRICEBUY, "
                            + "ticketlines.PRICE AS PRICESELL, "
                            + "ROUND(SUM(COALESCE(ticketlines.LINE_TAX, (ticketlines.PRICE * ticketlines.UNITS) * COALESCE(ticketlines.TAX_RATE, taxes.RATE)))) AS TAXES, "
                            + "ROUND(SUM(COALESCE(ticketlines.LINE_TOTAL, (ticketlines.PRICE * ticketlines.UNITS) + ((ticketlines.PRICE * ticketlines.UNITS) * COALESCE(ticketlines.TAX_RATE, taxes.RATE))))) AS GROSSTOTAL "
                            + "FROM ticketlines INNER JOIN tickets ON tickets.ID = ticketlines.TICKET "
                            + "INNER JOIN receipts ON receipts.ID = tickets.ID "
                            + "LEFT OUTER JOIN products ON ticketlines.PRODUCT = products.ID "
                            + "LEFT OUTER JOIN taxes ON ticketlines.TAXID = taxes.ID "
                            + "GROUP BY COALESCE(ticketlines.PRODUCT_NAME, products.NAME), COALESCE(ticketlines.PRODUCT_PRICEBUY, products.PRICEBUY), ticketlines.PRICE");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Arabica Coffee", rs.getString("NAME"));
                assertEquals(25.00, rs.getDouble("PRICEBUY"), 0.0001);
                assertEquals(50.00, rs.getDouble("PRICESELL"), 0.0001);
                assertEquals(15.00, rs.getDouble("TAXES"), 0.0001);
                assertEquals(115.00, rs.getDouble("GROSSTOTAL"), 0.0001);
            }
        }

        session.close();
    }

    private static void exec(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }
}
