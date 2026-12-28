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
package com.openbravo.pos.docseries;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Transaction;
import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("DocumentSeriesService Liquibase H2 Integration Tests (KP-224)")
class DocumentSeriesServiceTest extends AbstractLiquibaseDatabaseTest {

    private DataLogicDocumentSeries service;

    @BeforeEach
    void setUpService() {
        service = new DataLogicDocumentSeries(session());
    }

    @Test
    @DisplayName("Hierarchical scope resolution prefers Terminal > Store > Company and supports preview + allocation")
    void resolvesHierarchicalScopeAndAllocatesSequentially() throws Exception {
        Instant t1 = Instant.parse("2026-12-01T10:00:00Z");

        service.create(new CreateDocumentSeriesCommand(
                "ser-company", "DEFAULT", "ALL", "ALL", "default",
                DocumentType.SALE_INVOICE.code(), "COMP2026", "Company Invoices",
                "FT-COMP/", null, "/", 4, 1L, null, 1, ResetPolicy.NEVER,
                null, RegistrationStatus.NOT_REQUIRED, true, false, null, null, true));

        service.create(new CreateDocumentSeriesCommand(
                "ser-store", "DEFAULT", "STORE-1", "ALL", "default",
                DocumentType.SALE_INVOICE.code(), "S1-2026", "Store 1 Invoices",
                "FT-S1/", null, "/", 4, 1L, null, 1, ResetPolicy.NEVER,
                null, RegistrationStatus.NOT_REQUIRED, true, false, null, null, true));

        service.create(new CreateDocumentSeriesCommand(
                "ser-terminal", "DEFAULT", "STORE-1", "POS-01", "default",
                DocumentType.SALE_INVOICE.code(), "T1-2026", "Terminal 1 Invoices",
                "FT-T1/", null, "/", 4, 1L, null, 1, ResetPolicy.NEVER,
                null, RegistrationStatus.NOT_REQUIRED, true, false, null, null, true));

        // Terminal match
        AllocateDocumentNumberCommand termCmd = new AllocateDocumentNumberCommand(
                DocumentType.SALE_INVOICE.code(), "DEFAULT", "STORE-1", "POS-01", t1, ZoneOffset.UTC);
        assertEquals("FT-T1/0001", service.previewNextNumber(termCmd).orElseThrow().formattedNumber());
        // Preview must not mutate sequence
        assertEquals("FT-T1/0001", service.allocateNext(termCmd).formattedNumber());
        assertEquals("FT-T1/0002", service.allocateNext(termCmd).formattedNumber());

        // Store match (POS-02 has no terminal series, falls back to STORE-1)
        AllocateDocumentNumberCommand storeCmd = new AllocateDocumentNumberCommand(
                DocumentType.SALE_INVOICE.code(), "DEFAULT", "STORE-1", "POS-02", t1, ZoneOffset.UTC);
        assertEquals("FT-S1/0001", service.allocateNext(storeCmd).formattedNumber());

        // Company match (STORE-2 has no store series, falls back to ALL)
        AllocateDocumentNumberCommand compCmd = new AllocateDocumentNumberCommand(
                DocumentType.SALE_INVOICE.code(), "DEFAULT", "STORE-2", "POS-99", t1, ZoneOffset.UTC);
        assertEquals("FT-COMP/0001", service.allocateNext(compCmd).formattedNumber());
    }

    @Test
    @DisplayName("One-step deactivate(id) sets active = false and post-use immutability blocks structural edits & delete")
    void enforcesPostUseImmutabilityAndEasyDeactivation() throws Exception {
        DocumentSeriesInfo created = service.create(new CreateDocumentSeriesCommand(
                "ser-lock", "DEFAULT", "ALL", "ALL", "default",
                DocumentType.SALE_SIMPLIFIED.code(), "2026A", "Retail Receipts",
                "FS/{YEAR}/", null, "/", 6, 1L, 100L, 1, ResetPolicy.NEVER,
                null, RegistrationStatus.NOT_REQUIRED, true, false, null, null, true));

        // Allocate #1 -> series is now used
        IssuedDocumentNumber first = service.allocateNext(AllocateDocumentNumberCommand.of(DocumentType.SALE_SIMPLIFIED));
        assertEquals(1L, first.sequenceNumber());

        // Structural mutation rejected
        DocumentSeriesException structuralEx = assertThrows(DocumentSeriesException.class, () ->
                service.update(new UpdateDocumentSeriesCommand(
                        created.id(), null, "CHANGED/", null, null, null, null, null, null, null, null, null, null)));
        assertEquals(DocumentSeriesException.ErrorCode.IMMUTABLE_USED_SERIES, structuralEx.getErrorCode());

        // Delete rejected
        DocumentSeriesException deleteEx = assertThrows(DocumentSeriesException.class, () ->
                service.delete(created.id()));
        assertEquals(DocumentSeriesException.ErrorCode.IMMUTABLE_USED_SERIES, deleteEx.getErrorCode());

        // Allowed updates: rename & extend end_number upward
        DocumentSeriesInfo renamed = service.update(new UpdateDocumentSeriesCommand(
                created.id(), "Retail Receipts Extended", null, null, null, null, null, 500L, null, null, null, null, null));
        assertEquals("Retail Receipts Extended", renamed.name());
        assertEquals(500L, renamed.endNumber());

        // Easy one-step active = false
        DocumentSeriesInfo deactivated = service.deactivate(created.id());
        assertFalse(deactivated.active());
        assertEquals(Optional.empty(), service.tryAllocateNext(AllocateDocumentNumberCommand.of(DocumentType.SALE_SIMPLIFIED)));

        // Re-activate works
        DocumentSeriesInfo reactivated = service.activate(created.id());
        assertTrue(reactivated.active());
        assertEquals(2L, service.allocateNext(AllocateDocumentNumberCommand.of(DocumentType.SALE_SIMPLIFIED)).sequenceNumber());
    }

    @Test
    @DisplayName("Locale bootstrap sets up pt-PT and pt-CV series with Consulta de Mesa (CM) and fiscal webservice registration")
    void bootstrapsPortugalAndCaboVerdeLocalesAndRegistersViaFiscalPort() throws Exception {
        // 1. Portugal bootstrap (idempotent)
        List<DocumentSeriesInfo> ptSeries = service.bootstrapLocale(
                new BootstrapLocaleSeriesCommand("pt-PT", "DEFAULT", "LISBON", "ALL", 2026));
        assertEquals(9, ptSeries.size());
        assertTrue(service.bootstrapLocale(
                new BootstrapLocaleSeriesCommand("pt-PT", "DEFAULT", "LISBON", "ALL", 2026)).isEmpty());

        DocumentSeriesInfo ptPreview = ptSeries.stream()
                .filter(s -> DocumentType.SALE_TICKET_PREVIEW.code().equals(s.docType()))
                .findFirst().orElseThrow();
        assertEquals("CM {CODE}/", ptPreview.prefixTemplate());
        assertEquals(RegistrationStatus.PENDING_REGISTRATION, ptPreview.registrationStatus());

        // Allocation blocked until registered with AT
        AllocateDocumentNumberCommand ptPreviewCmd = new AllocateDocumentNumberCommand(
                DocumentType.SALE_TICKET_PREVIEW.code(), "DEFAULT", "LISBON", "POS-1",
                Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
        DocumentSeriesException notRegEx = assertThrows(DocumentSeriesException.class,
                () -> service.allocateNext(ptPreviewCmd));
        assertEquals(DocumentSeriesException.ErrorCode.NOT_REGISTERED, notRegEx.getErrorCode());

        // Register via FiscalSeriesRegistrationPort (simulating AT SeriesWS returning ATCUD code)
        FiscalSeriesRegistrationPort atMockPort = new FiscalSeriesRegistrationPort() {
            @Override
            public String localeCode() {
                return "pt-PT";
            }

            @Override
            public RegistrationResult registerSeries(DocumentSeriesInfo series) {
                return new RegistrationResult(
                        "JF839201",
                        RegistrationStatus.REGISTERED,
                        Instant.parse("2026-12-01T12:00:00Z"),
                        "AT SeriesWS OK");
            }
        };
        DocumentSeriesInfo registered = service.registerWithFiscalAuthority(ptPreview.id(), atMockPort);
        assertEquals(RegistrationStatus.REGISTERED, registered.registrationStatus());
        assertEquals("JF839201", registered.fiscalCertificationCode());

        // Now allocation succeeds and returns ATCUD certification code
        IssuedDocumentNumber cm1 = service.allocateNext(ptPreviewCmd);
        assertEquals("CM 2026A/000001", cm1.formattedNumber());
        assertEquals("JF839201", cm1.fiscalCertificationCode());
        assertTrue(cm1.requiresCryptoHash());

        // 2. Cabo Verde bootstrap + manual portal registration fallback
        List<DocumentSeriesInfo> cvSeries = service.bootstrapLocale(
                new BootstrapLocaleSeriesCommand("pt-CV", "DEFAULT", "PRAIA", "ALL", 2026));
        assertEquals(8, cvSeries.size());

        DocumentSeriesInfo cvInvoice = cvSeries.stream()
                .filter(s -> DocumentType.SALE_INVOICE.code().equals(s.docType()))
                .findFirst().orElseThrow();
        service.registerManually(new RegisterDocumentSeriesCommand(
                cvInvoice.id(), "DNRE-LED-2026-001", RegistrationStatus.REGISTERED, Instant.parse("2026-12-01T12:05:00Z")));

        AllocateDocumentNumberCommand cvInvCmd = new AllocateDocumentNumberCommand(
                DocumentType.SALE_INVOICE.code(), "DEFAULT", "PRAIA", "POS-1",
                Instant.parse("2026-12-01T12:10:00Z"), ZoneOffset.UTC);
        IssuedDocumentNumber cvIssued = service.allocateNext(cvInvCmd);
        assertEquals("FT 2026A/000001", cvIssued.formattedNumber());
        assertEquals("DNRE-LED-2026-001", cvIssued.fiscalCertificationCode());
    }

    @Test
    @DisplayName("Transaction rollback leaves zero sequence gap and ticket_references links Preview to Invoice")
    void rollbackPreservesGaplessSequenceAndPersistsTicketReferences() throws Exception {
        service.bootstrapLocale(new BootstrapLocaleSeriesCommand("default", "DEFAULT", "ALL", "ALL", 2026));

        Instant ts = Instant.parse("2026-12-01T15:00:00Z");
        AllocateDocumentNumberCommand invCmd = new AllocateDocumentNumberCommand(
                DocumentType.SALE_INVOICE.code(), "DEFAULT", "ALL", "ALL", ts, ZoneOffset.UTC);

        // Allocate #1 inside a Transaction that fails -> must roll back!
        Transaction<Void> failingTx = new Transaction<>(session()) {
            @Override
            protected Void transact() throws BasicException {
                IssuedDocumentNumber allocated = service.allocateNext(invCmd);
                assertEquals("FT/2026/000001", allocated.formattedNumber());
                throw new BasicException("Simulated payment failure after sequence allocation");
            }
        };
        assertThrows(BasicException.class, failingTx::execute);

        // Next real allocation MUST still receive #1 (zero gap!)
        IssuedDocumentNumber committed = service.allocateNext(invCmd);
        assertEquals("FT/2026/000001", committed.formattedNumber());
        assertEquals(1L, committed.sequenceNumber());

        // Persist a paid invoice ticket and link an originating Ticket Preview reference
        seedMinimalTicket("inv-uuid-1", committed.formattedNumber(), ts);
        service.addTicketReference(new TicketReference(
                "ref-1",
                "inv-uuid-1",
                "preview-uuid-1",
                DocumentType.SALE_TICKET_PREVIEW.code(),
                "TP/2026/000001",
                ts,
                TicketReferenceRelation.ORIGINATING_DOC,
                ts
        ));

        List<TicketReference> refs = service.findTicketReferences("inv-uuid-1");
        assertEquals(1, refs.size());
        assertEquals("TP/2026/000001", refs.get(0).refDocNumber());
        assertEquals(TicketReferenceRelation.ORIGINATING_DOC, refs.get(0).relationType());
    }

    private void seedMinimalTicket(String ticketId, String docNumber, Instant ts) throws Exception {
        Timestamp now = Timestamp.from(ts);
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
                ps.setString(1, ticketId);
                ps.setString(2, "cash-1");
                ps.setTimestamp(3, now);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO tickets (id, tickettype, ticketid, person, status, doc_type, doc_number) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, ticketId);
                ps.setInt(2, 0);
                ps.setInt(3, 1);
                ps.setString(4, "person-1");
                ps.setInt(5, 0);
                ps.setString(6, DocumentType.SALE_INVOICE.code());
                ps.setString(7, docNumber);
                ps.executeUpdate();
            }
        }
    }
}
