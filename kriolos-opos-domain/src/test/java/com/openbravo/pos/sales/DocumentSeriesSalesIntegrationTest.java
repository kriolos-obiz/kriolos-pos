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

import com.openbravo.basic.BasicException;
import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import com.openbravo.pos.docseries.BootstrapLocaleSeriesCommand;
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.DocumentSeriesTicketInterceptor;
import com.openbravo.pos.docseries.DocumentType;
import com.openbravo.pos.docseries.RegisterDocumentSeriesCommand;
import com.openbravo.pos.docseries.RegistrationStatus;
import com.openbravo.pos.docseries.TicketReference;
import com.openbravo.pos.docseries.TicketReferenceRelation;
import com.openbravo.pos.payment.PaymentInfoCash;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.UserInfo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("deprecation")
@DisplayName("DocumentSeries + DataLogicSales.saveTicket ACID Integration Tests (KP-225)")
class DocumentSeriesSalesIntegrationTest extends AbstractLiquibaseDatabaseTest {

    private static final Instant T_2026 = Instant.parse("2026-12-01T18:00:00Z");

    private DataLogicSales dlSales;
    private DataLogicDocumentSeries docSeriesService;

    @BeforeEach
    void setUpFixtures() throws Exception {
        dlSales = new DataLogicSales();
        dlSales.init(session());
        docSeriesService = new DataLogicDocumentSeries(session());
        dlSales.addTicketLifecycleInterceptor(new DocumentSeriesTicketInterceptor(docSeriesService));

        Timestamp now = Timestamp.from(T_2026);
        try (Connection conn = openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO roles (id, name, permissions) VALUES (?, ?, ?)")) {
                ps.setString(1, "role-1");
                ps.setString(2, "Admin");
                ps.setBytes(3, new byte[0]);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO people (id, name, role, visible) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, "user-1");
                ps.setString(2, "Cashier One");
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
                    "INSERT INTO locations (id, name) VALUES (?, ?)")) {
                ps.setString(1, "LOC-01");
                ps.setString(2, "Main Store");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO taxcategories (id, name) VALUES (?, ?)")) {
                ps.setString(1, "taxcat-1");
                ps.setString(2, "Standard VAT");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO taxes (id, name, category, rate, ratecascade) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, "tax-1");
                ps.setString(2, "IVA 23%");
                ps.setString(3, "taxcat-1");
                ps.setDouble(4, 0.23);
                ps.setBoolean(5, false);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO categories (id, name) VALUES (?, ?)")) {
                ps.setString(1, "cat-1");
                ps.setString(2, "Beverages");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO products (id, reference, code, name, pricebuy, pricesell, category, taxcat) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, "prod-1");
                ps.setString(2, "REF-COFFEE");
                ps.setString(3, "5601234567890");
                ps.setString(4, "Espresso");
                ps.setDouble(5, 0.30);
                ps.setDouble(6, 1.00);
                ps.setString(7, "cat-1");
                ps.setString(8, "taxcat-1");
                ps.executeUpdate();
            }
            // Seed legacy ticket sequence tables
            execSql("INSERT INTO ticketsnum (id) VALUES (0)");
            execSql("INSERT INTO ticketsnum_refund (id) VALUES (0)");
            execSql("INSERT INTO ticketsnum_payment (id) VALUES (0)");
        }
    }

    @Test
    @DisplayName("Portugal Ticket Preview (CM) links to paid Invoice (FS), embeds docNumber in WORM hash, and skips stock for preview")
    void ticketPreviewToPaidInvoiceEndToEndWithHashAndReferences() throws Exception {
        // Bootstrap pt-PT and register CM + FS with AT ATCUD codes
        List<DocumentSeriesInfo> ptSeries = docSeriesService.bootstrapLocale(
                new BootstrapLocaleSeriesCommand("pt-PT", "DEFAULT", "LOC-01", "ALL", 2026));
        for (DocumentSeriesInfo s : ptSeries) {
            if (DocumentType.SALE_TICKET_PREVIEW.code().equals(s.docType())
                    || DocumentType.SALE_SIMPLIFIED.code().equals(s.docType())) {
                docSeriesService.registerManually(new RegisterDocumentSeriesCommand(
                        s.id(), "JF839201", RegistrationStatus.REGISTERED, T_2026));
            }
        }

        // 1. Issue Ticket Preview (Consulta de Mesa) BEFORE payment
        TicketInfo preview = buildTicket(TicketInfo.RECEIPT_PREVIEW, "cash-1");
        dlSales.saveTicket(preview, "LOC-01");

        assertEquals("CM 2026A/000001", preview.getDocNumber());
        assertEquals(DocumentType.SALE_TICKET_PREVIEW.code(), preview.getDocType());
        assertNotNull(preview.getDocSeriesId());

        // Preview must NOT record stock movements
        assertEquals(0, countRows("stockdiary"));

        // 2. Customer pays -> issue paid Simplified Invoice referencing the Ticket Preview (CM)
        TicketInfo invoice = buildTicket(TicketInfo.RECEIPT_NORMAL, "cash-1");
        invoice.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        invoice.addTicketReference(new TicketReference(
                "ref-cm-1",
                invoice.getId(),
                preview.getId(),
                preview.getDocType(),
                preview.getDocNumber(),
                preview.getFinalizedAt(),
                TicketReferenceRelation.ORIGINATING_DOC,
                T_2026
        ));
        dlSales.saveTicket(invoice, "LOC-01");

        assertEquals("FS 2026A/000001", invoice.getDocNumber());
        assertEquals(DocumentType.SALE_SIMPLIFIED.code(), invoice.getDocType());
        assertEquals(1, countRows("stockdiary"));

        // 3. Reload invoice and verify doc_number, WORM signedPayload inclusion, and Ticket Preview reference
        TicketInfo loaded = dlSales.loadTicket(TicketInfo.RECEIPT_NORMAL, invoice.getTicketId());
        assertNotNull(loaded);
        assertEquals("FS 2026A/000001", loaded.getDocNumber());
        assertEquals(invoice.getDocSeriesId(), loaded.getDocSeriesId());
        assertEquals(1, loaded.getSecurityRecords().size());
        assertTrue(loaded.getSecurityRecords().get(0).signedPayload().contains("FS 2026A/000001"));
        assertEquals(1, loaded.getTicketReferences().size());
        assertEquals("CM 2026A/000001", loaded.getTicketReferences().get(0).refDocNumber());
        assertEquals(preview.getId(), loaded.getTicketReferences().get(0).refTicketId());
    }

    @Test
    @DisplayName("Failed checkout rolls back doc_series.current_index atomically (zero sequence gap)")
    void failedSaveTicketRollsBackDocumentSeriesCounter() throws Exception {
        docSeriesService.bootstrapLocale(
                new BootstrapLocaleSeriesCommand("default", "DEFAULT", "ALL", "ALL", 2026));

        // Use an invalid closedcash id ("missing-cash") so INSERT INTO receipts fails FK AFTER doc_series allocation
        TicketInfo doomed = buildTicket(TicketInfo.RECEIPT_NORMAL, "missing-cash");
        doomed.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        assertThrows(BasicException.class, () -> dlSales.saveTicket(doomed, "LOC-01"));

        // Next valid checkout MUST still receive #1 (FS/2026/000001) — zero gap!
        TicketInfo valid = buildTicket(TicketInfo.RECEIPT_NORMAL, "cash-1");
        valid.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        dlSales.saveTicket(valid, "LOC-01");

        assertEquals("FS/2026/000001", valid.getDocNumber());
    }

    @Test
    @DisplayName("Gracefully falls back to legacy ticketnum when no series exists and respects pre-assigned docNumber")
    void legacyFallbackAndIdempotencyGuard() throws Exception {
        // 1. No series configured -> falls back to legacy ticketnum with null docNumber
        TicketInfo legacy = buildTicket(TicketInfo.RECEIPT_NORMAL, "cash-1");
        legacy.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        dlSales.saveTicket(legacy, "LOC-01");
        assertNull(legacy.getDocNumber());
        assertTrue(legacy.getTicketId() > 0);

        // 2. Bootstrap default series, then save a ticket with pre-assigned docNumber -> must NOT burn #1
        docSeriesService.bootstrapLocale(
                new BootstrapLocaleSeriesCommand("default", "DEFAULT", "ALL", "ALL", 2026));
        TicketInfo preAssigned = buildTicket(TicketInfo.RECEIPT_NORMAL, "cash-1");
        preAssigned.setDocType(DocumentType.SALE_SIMPLIFIED.code());
        preAssigned.setDocNumber("OFFLINE-00099");
        preAssigned.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        dlSales.saveTicket(preAssigned, "LOC-01");
        assertEquals("OFFLINE-00099", preAssigned.getDocNumber());

        // Subsequent normal ticket still gets #1
        TicketInfo next = buildTicket(TicketInfo.RECEIPT_NORMAL, "cash-1");
        next.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        dlSales.saveTicket(next, "LOC-01");
        assertEquals("FS/2026/000001", next.getDocNumber());
    }

    private TicketInfo buildTicket(int ticketType, String activeCashId) {
        TicketInfo ticket = new TicketInfo();
        ticket.setTicketType(ticketType);
        ticket.setActiveCash(activeCashId);
        ticket.setHost("POS-01");
        ticket.setDate(Date.from(T_2026));
        ticket.setFinalizedAt(T_2026);
        ticket.setUser(new UserInfo("user-1", "Cashier One"));

        TaxInfo tax = new TaxInfo("tax-1", "IVA 23%", "taxcat-1", null, null, 0.23, false, 0);
        Properties lineProps = new Properties();
        lineProps.setProperty("product.name", "Espresso");
        lineProps.setProperty("product.reference", "REF-COFFEE");
        lineProps.setProperty("product.code", "5601234567890");
        lineProps.setProperty("product.categoryid", "cat-1");
        TicketLineInfo line = new TicketLineInfo("prod-1", 1.0, 1.00, tax, lineProps);
        ticket.addLine(line);
        return ticket;
    }

    private int countRows(String table) throws Exception {
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }
}
