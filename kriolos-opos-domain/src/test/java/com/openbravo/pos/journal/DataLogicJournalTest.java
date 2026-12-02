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
package com.openbravo.pos.journal;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import com.openbravo.pos.data.DBMigrator;
import com.openbravo.pos.docseries.AllocateDocumentNumberCommand;
import com.openbravo.pos.docseries.BootstrapLocaleSeriesCommand;
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesTicketInterceptor;
import com.openbravo.pos.docseries.DocumentType;
import com.openbravo.pos.payment.PaymentInfoCash;
import com.openbravo.pos.sales.DataLogicSales;
import com.openbravo.pos.spi.journal.JournalChainVerificationResult;
import com.openbravo.pos.spi.journal.JournalContext;
import com.openbravo.pos.spi.journal.JournalEntry;
import com.openbravo.pos.spi.journal.JournalEventType;
import com.openbravo.pos.spi.journal.JournalQuery;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.JournalServiceRegistry;
import com.openbravo.pos.spi.journal.NoOpJournalService;
import com.openbravo.pos.spi.journal.RecordJournalEventCommand;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.UserInfo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("deprecation")
@DisplayName("DataLogicJournal, SPI Discovery & Ticket Interceptor Integration Tests (KP-229)")
class DataLogicJournalTest extends AbstractLiquibaseDatabaseTest {

    private static final Instant T_2026 = Instant.parse("2026-12-02T01:00:00Z");

    @Test
    @DisplayName("ServiceLoader discovers JdbcJournalProvider when enabled and returns NoOpJournalService when disabled")
    void spiDiscoveryAndDisableToggle() {
        JournalService disabled = JournalServiceRegistry.resolve(JournalContext.disabled());
        assertSame(NoOpJournalService.INSTANCE, disabled);
        assertFalse(disabled.isEnabled());

        JournalService enabled = JournalServiceRegistry.resolve(
                JournalContext.enabledWith(JournalContext.ATTR_SESSION, session()));
        assertTrue(enabled.isEnabled());
        assertTrue(enabled instanceof DataLogicJournal);
    }

    @Test
    @DisplayName("Records sync and async batches, filters queries, and detects out-of-band tampering via verifyChain()")
    void recordsSyncAsyncAndDetectsTampering() throws Exception {
        DataLogicJournal journal = new DataLogicJournal(session());

        JournalEntry e1 = journal.record(RecordJournalEventCommand.of(
                JournalEventType.SECURITY_USER_LOGGED_IN,
                "user-1", "POS-01", "LOC-01", "user-1",
                "{\"role\":\"Manager\"}"));
        assertEquals(JournalEntry.GENESIS_HASH, e1.prevHash());

        journal.recordAsync(RecordJournalEventCommand.of(
                JournalEventType.SALES_PRODUCT_ADDED,
                "user-1", "POS-01", "LOC-01", "order-1",
                "{\"productId\":\"SKU-001\",\"qty\":2}"));
        journal.recordAsync(RecordJournalEventCommand.of(
                JournalEventType.CASH_DRAWER_OPENED,
                "user-2", "POS-02", "LOC-01", null,
                "{\"reason\":\"Change\"}"));

        // Before flush, only sync entry is persisted
        assertEquals(1, journal.queryEvents(JournalQuery.recent(10)).size());
        journal.flush();
        assertEquals(3, journal.queryEvents(JournalQuery.recent(10)).size());

        // Filtered query
        List<JournalEntry> drawerEvents = journal.queryEvents(new JournalQuery(
                JournalEventType.CASH_DRAWER_OPENED.code(), "user-2", "POS-02", null, null, null, null, 10));
        assertEquals(1, drawerEvents.size());

        // Intact chain verification
        JournalChainVerificationResult intact = journal.verifyChain();
        assertTrue(intact.valid());
        assertEquals(3L, intact.entriesChecked());

        // Simulate out-of-band SQL tampering -> verifyChain() MUST detect it!
        execSql("UPDATE pos_journal SET payload_json = '{\"role\":\"HACKED\"}' WHERE event_id = '" + e1.eventId() + "'");
        JournalChainVerificationResult tampered = journal.verifyChain();
        assertFalse(tampered.valid());
        assertEquals(e1.eventId(), tampered.firstBrokenEventId());
    }

    @Test
    @DisplayName("DocumentSeries + AuditJournal interceptors compose atomically inside DataLogicSales.saveTicket and roll back together")
    void salesPipelineComposesDocumentSeriesAndAuditJournalAtomically() throws Exception {
        seedSalesFixtures();

        DataLogicSales dlSales = new DataLogicSales();
        dlSales.init(session());
        DataLogicDocumentSeries docSeries = new DataLogicDocumentSeries(session());
        docSeries.bootstrapLocale(new BootstrapLocaleSeriesCommand("default", "DEFAULT", "ALL", "ALL", 2026));
        DataLogicJournal journal = new DataLogicJournal(session());

        dlSales.addTicketLifecycleInterceptor(new DocumentSeriesTicketInterceptor(docSeries));
        dlSales.addTicketLifecycleInterceptor(new AuditJournalTicketInterceptor(journal));

        // 1. Valid checkout commits BOTH doc_series increment AND pos_journal events atomically
        TicketInfo valid = buildTicket("cash-1");
        dlSales.saveTicket(valid, "LOC-01");

        assertEquals("FS/2026/000001", valid.getDocNumber());
        List<JournalEntry> entries = journal.queryEvents(JournalQuery.forEntity(valid.getId()));
        assertEquals(2, entries.size()); // Sales.PaymentTendered + Sales.OrderCompleted
        assertTrue(entries.stream().anyMatch(e -> JournalEventType.SALES_ORDER_COMPLETED.code().equals(e.eventType())
                && e.payloadJson().contains("FS/2026/000001")));
        assertTrue(entries.stream().anyMatch(e -> JournalEventType.SALES_PAYMENT_TENDERED.code().equals(e.eventType())));
        assertTrue(journal.verifyChain().valid());

        // 2. Failing checkout rolls back BOTH doc_series AND pos_journal (zero phantom audit events!)
        TicketInfo doomed = buildTicket("missing-cash");
        assertThrows(BasicException.class, () -> dlSales.saveTicket(doomed, "LOC-01"));
        assertTrue(journal.queryEvents(JournalQuery.forEntity(doomed.getId())).isEmpty());
        assertEquals(2, journal.queryEvents(JournalQuery.recent(20)).size());
    }

    @Test
    @DisplayName("Real SQLite Session stores ISO timestamps, allocates doc_series without FOR UPDATE, and chains multiple journal events")
    void realSqliteEndToEndDocumentSeriesAndAuditJournal() throws Exception {
        Session sqliteSession = new Session("jdbc:sqlite::memory:", null, null);
        try {
            DBMigrator.execDBMigration(sqliteSession.getConnection());

            DataLogicDocumentSeries sqliteSeries = new DataLogicDocumentSeries(sqliteSession);
            sqliteSeries.bootstrapLocale(new BootstrapLocaleSeriesCommand("default", "DEFAULT", "ALL", "ALL", 2026));
            assertEquals("FS/2026/000001",
                    sqliteSeries.allocateNext(AllocateDocumentNumberCommand.of(DocumentType.SALE_SIMPLIFIED)).formattedNumber());
            assertEquals("FS/2026/000002",
                    sqliteSeries.allocateNext(AllocateDocumentNumberCommand.of(DocumentType.SALE_SIMPLIFIED)).formattedNumber());

            DataLogicJournal sqliteJournal = new DataLogicJournal(sqliteSession);
            sqliteJournal.record(RecordJournalEventCommand.of(
                    JournalEventType.SALES_PAYMENT_TENDERED, "user-1", "POS-01", "LOC-01", "tkt-1", "{\"amount\":10.0}"));
            sqliteJournal.record(RecordJournalEventCommand.of(
                    JournalEventType.SALES_ORDER_COMPLETED, "user-1", "POS-01", "LOC-01", "tkt-1", "{\"docNumber\":\"FS/2026/000001\"}"));

            assertEquals(2, sqliteJournal.queryEvents(JournalQuery.recent(10)).size());
            JournalChainVerificationResult verification = sqliteJournal.verifyChain();
            assertTrue(verification.valid(), verification.message());
            assertEquals(2L, verification.entriesChecked());
        } finally {
            sqliteSession.close();
        }
    }

    private void seedSalesFixtures() throws Exception {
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
                ps.setString(2, "REF-1");
                ps.setString(3, "5600001");
                ps.setString(4, "Coffee");
                ps.setDouble(5, 0.30);
                ps.setDouble(6, 1.00);
                ps.setString(7, "cat-1");
                ps.setString(8, "taxcat-1");
                ps.executeUpdate();
            }
            execSql("INSERT INTO ticketsnum (id) VALUES (0)");
            execSql("INSERT INTO ticketsnum_refund (id) VALUES (0)");
            execSql("INSERT INTO ticketsnum_payment (id) VALUES (0)");
        }
    }

    private TicketInfo buildTicket(String activeCashId) {
        TicketInfo ticket = new TicketInfo();
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setActiveCash(activeCashId);
        ticket.setHost("POS-01");
        ticket.setDate(Date.from(T_2026));
        ticket.setFinalizedAt(T_2026);
        ticket.setUser(new UserInfo("user-1", "Cashier One"));

        TaxInfo tax = new TaxInfo("tax-1", "IVA 23%", "taxcat-1", null, null, 0.23, false, 0);
        Properties props = new Properties();
        props.setProperty("product.name", "Coffee");
        ticket.addLine(new TicketLineInfo("prod-1", 1.0, 1.00, tax, props));
        ticket.setPayments(List.of(new PaymentInfoCash(1.23, 2.00, 0.77)));
        return ticket;
    }
}
