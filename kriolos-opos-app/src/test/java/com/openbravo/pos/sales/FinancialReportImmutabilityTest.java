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
import com.openbravo.pos.data.DBMigrator;
import com.openbravo.pos.payment.PaymentInfoCash;
import com.openbravo.pos.reports.CategorySalesLine;
import com.openbravo.pos.reports.FinancialReport;
import com.openbravo.pos.reports.FinancialReportServiceImpl;
import com.openbravo.pos.reports.ProductSalesLine;
import com.openbravo.pos.reports.SalesLine;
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
 * H2 mutation-resistance contract test for KP-220:
 * verifies Close Cash ({@link FinancialReportServiceImpl}) and Priority 1 tax/profit reports
 * remain 100% immutable after live master tables are edited.
 */
@DisplayName("Close Cash & Priority 1 Reports Immutability Tests (KP-220)")
class FinancialReportImmutabilityTest {

    @Test
    @DisplayName("Close Cash and Priority 1 tax/sales/profit reports resist master-data mutations")
    void closeCashAndPriority1ReportsRemainImmutableAfterMasterEdits() throws Exception {
        String url = "jdbc:h2:mem:kp220_test_" + System.nanoTime()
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

        TaxInfo taxStd15 = new TaxInfo("tax-std-15", "IVA Standard 15%", "tcat-std", null, null, 0.15, false, 1);
        TicketInfo ticket = new TicketInfo();
        ticket.setId("tkt-rep-1");
        ticket.setTicketId(2001);
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setDate(Date.from(saleTime));
        ticket.setFinalizedAt(saleTime);
        ticket.setActiveCash("cash-1");
        ticket.setHost("POS-01");
        ticket.setUser(new UserInfo("person-1", "Maria Silva"));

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
            exec(conn, "UPDATE taxcategories SET name = 'MUTATED TAXCAT' WHERE id = 'tcat-std'");
        }

        // 1. Verify FinancialReportServiceImpl (Close Cash)
        FinancialReportServiceImpl reportService = new FinancialReportServiceImpl(session);
        FinancialReport report = reportService.getFinancialReport("cash-1", Date.from(shiftStart), Date.from(shiftEnd));

        assertEquals(115.00, report.getCategorySalesTotal(), 0.0001);
        assertEquals(1, report.getCategorySalesLines().size());
        CategorySalesLine catLine = report.getCategorySalesLines().get(0);
        assertEquals("Beverages", catLine.printCategoryName());
        assertEquals(115.00, catLine.getCategorySum(), 0.0001);

        assertEquals(15.00, report.getSalesTaxes(), 0.0001);
        assertEquals(1, report.getSalesLines().size());
        SalesLine taxLine = report.getSalesLines().get(0);
        assertEquals("Standard VAT", taxLine.getTaxName());
        assertEquals(15.00, taxLine.getTaxes(), 0.0001);
        assertEquals(100.00, taxLine.getTaxNet(), 0.0001);
        assertEquals(115.00, taxLine.getTaxGross(), 0.0001);

        assertEquals(115.00, report.getProductSalesTotal(), 0.0001);
        assertEquals(1, report.getProductSalesLines().size());
        ProductSalesLine prodLine = report.getProductSalesLines().get(0);
        assertEquals("Arabica Coffee", prodLine.printProductName());
        assertEquals(50.00, prodLine.getProductPrice(), 0.0001);
        assertEquals(0.15, prodLine.getTaxRate(), 0.000001);

        // 2. Verify Priority 1 Report SQL queries against mutated master tables
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            // sales_taxes.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(tickettaxes.TAX_CATEGORY_ID, tickettaxes.TAXID) AS TAXID, "
                            + "COALESCE(tickettaxes.TAX_CATEGORY_NAME, tickettaxes.TAX_NAME) AS TAXNAME, "
                            + "SUM(tickettaxes.AMOUNT) AS TOTALTAXES, SUM(tickettaxes.BASE) AS TOTALBASE "
                            + "FROM receipts INNER JOIN tickettaxes ON receipts.ID = tickettaxes.TICKET "
                            + "GROUP BY COALESCE(tickettaxes.TAX_CATEGORY_ID, tickettaxes.TAXID), "
                            + "COALESCE(tickettaxes.TAX_CATEGORY_NAME, tickettaxes.TAX_NAME)");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Standard VAT", rs.getString("TAXNAME"));
                assertEquals(15.00, rs.getDouble("TOTALTAXES"), 0.0001);
                assertEquals(100.00, rs.getDouble("TOTALBASE"), 0.0001);
            }

            // sales_saletaxes.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT tickets.TICKETID, receipts.DATENEW, payments.PAYMENT, "
                            + "COALESCE(tickettaxes.TAX_CATEGORY_NAME, tickettaxes.TAX_NAME) AS NAME, "
                            + "tickettaxes.AMOUNT, tickettaxes.BASE "
                            + "FROM receipts INNER JOIN tickets ON receipts.ID = tickets.ID "
                            + "INNER JOIN payments ON receipts.ID = payments.RECEIPT "
                            + "INNER JOIN tickettaxes ON receipts.ID = tickettaxes.TICKET");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Standard VAT", rs.getString("NAME"));
                assertEquals(15.00, rs.getDouble("AMOUNT"), 0.0001);
                assertEquals(100.00, rs.getDouble("BASE"), 0.0001);
            }

            // sales_taxcatsales.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT closedcash.DATEEND, "
                            + "COALESCE(ticketlines.TAX_NAME, taxes.NAME) AS TAXNAME, "
                            + "COALESCE(ticketlines.PRODUCT_CATEGORY_NAME, categories.NAME) AS NAME, "
                            + "SUM(ticketlines.UNITS) AS QTY, "
                            + "SUM(COALESCE(ticketlines.LINE_SUBTOTAL, ticketlines.PRICE * ticketlines.UNITS)) AS CATPRICE, "
                            + "SUM(COALESCE(ticketlines.LINE_TAX, (ticketlines.PRICE * COALESCE(ticketlines.TAX_RATE, taxes.RATE)) * ticketlines.UNITS)) AS CATTAX, "
                            + "SUM(COALESCE(ticketlines.LINE_TOTAL, (ticketlines.PRICE + (ticketlines.PRICE * COALESCE(ticketlines.TAX_RATE, taxes.RATE))) * ticketlines.UNITS)) AS CATTOTAL "
                            + "FROM receipts INNER JOIN closedcash ON closedcash.MONEY = receipts.MONEY "
                            + "INNER JOIN tickets ON receipts.ID = tickets.ID "
                            + "INNER JOIN ticketlines ON tickets.ID = ticketlines.TICKET "
                            + "LEFT OUTER JOIN taxes ON ticketlines.TAXID = taxes.ID "
                            + "LEFT OUTER JOIN products ON ticketlines.PRODUCT = products.ID "
                            + "LEFT OUTER JOIN categories ON products.CATEGORY = categories.ID "
                            + "GROUP BY closedcash.DATEEND, COALESCE(ticketlines.TAX_NAME, taxes.NAME), COALESCE(ticketlines.PRODUCT_CATEGORY_NAME, categories.NAME)");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("IVA Standard 15%", rs.getString("TAXNAME"));
                assertEquals("Beverages", rs.getString("NAME"));
                assertEquals(100.00, rs.getDouble("CATPRICE"), 0.0001);
                assertEquals(15.00, rs.getDouble("CATTAX"), 0.0001);
                assertEquals(115.00, rs.getDouble("CATTOTAL"), 0.0001);
            }

            // sales_productsalesprofit.bs & sales_productsalesprofit_1.bs
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(ticketlines.PRODUCT_REFERENCE, products.REFERENCE) AS REFERENCE, "
                            + "COALESCE(ticketlines.PRODUCT_CODE, products.CODE, '-') AS CODE, "
                            + "COALESCE(ticketlines.PRODUCT_NAME, products.NAME) AS NAME, "
                            + "COALESCE(ticketlines.PRODUCT_PRICEBUY, products.PRICEBUY) AS PRICEBUY, "
                            + "SUM(ticketlines.UNITS * COALESCE(ticketlines.PRODUCT_PRICEBUY, products.PRICEBUY)) AS COST_VALUE, "
                            + "SUM(ticketlines.UNITS * ticketlines.PRICE) - SUM(ticketlines.UNITS * COALESCE(ticketlines.PRODUCT_PRICEBUY, products.PRICEBUY)) AS ACTUAL_PROFIT "
                            + "FROM ticketlines INNER JOIN receipts ON ticketlines.TICKET = receipts.ID "
                            + "LEFT OUTER JOIN products ON ticketlines.PRODUCT = products.ID "
                            + "GROUP BY COALESCE(ticketlines.PRODUCT_REFERENCE, products.REFERENCE), "
                            + "COALESCE(ticketlines.PRODUCT_CODE, products.CODE, '-'), "
                            + "COALESCE(ticketlines.PRODUCT_NAME, products.NAME), "
                            + "COALESCE(ticketlines.PRODUCT_PRICEBUY, products.PRICEBUY)");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("REF-COF", rs.getString("REFERENCE"));
                assertEquals("5601001", rs.getString("CODE"));
                assertEquals("Arabica Coffee", rs.getString("NAME"));
                assertEquals(25.00, rs.getDouble("PRICEBUY"), 0.0001);
                assertEquals(50.00, rs.getDouble("COST_VALUE"), 0.0001);
                assertEquals(50.00, rs.getDouble("ACTUAL_PROFIT"), 0.0001);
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
