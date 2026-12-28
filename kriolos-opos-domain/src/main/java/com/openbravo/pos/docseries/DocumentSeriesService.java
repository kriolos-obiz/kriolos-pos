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
import java.util.List;
import java.util.Optional;

/**
 * Application service port for managing and allocating Document Number Series (GitHub Issue #87)
 * and Ticket Document References ({@code ticket_references}).
 */
public interface DocumentSeriesService {

    DocumentSeriesInfo create(CreateDocumentSeriesCommand command) throws BasicException;

    DocumentSeriesInfo update(UpdateDocumentSeriesCommand command) throws BasicException;

    /**
     * Toggles {@code doc_series.active} ({@code true} / {@code false}) in a single operation.
     */
    DocumentSeriesInfo setActive(SetDocumentSeriesActiveCommand command) throws BasicException;

    /**
     * Convenience shortcut to set {@code active = false} on a series.
     */
    default DocumentSeriesInfo deactivate(String seriesId) throws BasicException {
        return setActive(SetDocumentSeriesActiveCommand.deactivate(seriesId));
    }

    /**
     * Convenience shortcut to set {@code active = true} on a series.
     */
    default DocumentSeriesInfo activate(String seriesId) throws BasicException {
        return setActive(SetDocumentSeriesActiveCommand.activate(seriesId));
    }

    /**
     * Deletes an unused series ({@code current_index == 0}).
     * Throws {@link DocumentSeriesException} with {@code IMMUTABLE_USED_SERIES} if already used.
     */
    void delete(String seriesId) throws BasicException;

    Optional<DocumentSeriesInfo> findById(String seriesId) throws BasicException;

    List<DocumentSeriesInfo> listAll() throws BasicException;

    List<DocumentSeriesInfo> listByDocType(String docType) throws BasicException;

    /**
     * Resolves the highest-specificity active series ({@code Terminal > Store > Company})
     * matching {@code command.docType()}, scope, and validity window.
     */
    Optional<DocumentSeriesInfo> resolveActiveSeries(AllocateDocumentNumberCommand command) throws BasicException;

    /**
     * Non-mutating preview of the next formatted document number for the resolved series.
     */
    Optional<IssuedDocumentNumber> previewNextNumber(AllocateDocumentNumberCommand command) throws BasicException;

    /**
     * Atomically locks the resolved series row ({@code SELECT ... FOR UPDATE}), computes the next
     * sequence number, persists {@code current_index}, and returns the {@link IssuedDocumentNumber}.
     * Participates in the caller's active {@link com.openbravo.data.loader.Transaction} when present.
     */
    IssuedDocumentNumber allocateNext(AllocateDocumentNumberCommand command) throws BasicException;

    /**
     * Same as {@link #allocateNext(AllocateDocumentNumberCommand)}, returning {@link Optional#empty()}
     * when no active series is configured for the requested document type and scope.
     */
    Optional<IssuedDocumentNumber> tryAllocateNext(AllocateDocumentNumberCommand command) throws BasicException;

    /**
     * Bootstraps all starter series for a locale (e.g. {@code pt-PT}, {@code pt-CV}, {@code default}),
     * skipping any series whose {@code (company, store, terminal, doc_type, code)} already exists.
     */
    List<DocumentSeriesInfo> bootstrapLocale(BootstrapLocaleSeriesCommand command) throws BasicException;

    /**
     * Records a manually obtained fiscal certification/validation code (e.g. from Portal das Finanças
     * or DNRE portal) and updates {@code registration_status}.
     */
    DocumentSeriesInfo registerManually(RegisterDocumentSeriesCommand command) throws BasicException;

    /**
     * Invokes a country-specific {@link FiscalSeriesRegistrationPort} web service adapter to register
     * the series and persists the returned {@code fiscal_certification_code} and {@code registration_status}.
     */
    DocumentSeriesInfo registerWithFiscalAuthority(String seriesId, FiscalSeriesRegistrationPort port)
            throws BasicException;

    /**
     * Persists a reference linking a finalized ticket (e.g. paid invoice) to an originating document
     * (e.g. Ticket Preview / Consulta de Mesa, Proforma, or parent Invoice).
     */
    void addTicketReference(TicketReference reference) throws BasicException;

    /**
     * Loads all document references attached to {@code ticketId}.
     */
    List<TicketReference> findTicketReferences(String ticketId) throws BasicException;

    /**
     * Removes document references attached to {@code ticketId} (used during ticket deletion cleanup).
     */
    void deleteTicketReferences(String ticketId) throws BasicException;
}
