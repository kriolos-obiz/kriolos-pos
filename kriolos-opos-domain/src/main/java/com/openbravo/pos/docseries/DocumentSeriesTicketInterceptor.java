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
import com.openbravo.pos.sales.TicketLifecycleInterceptor;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

/**
 * {@link TicketLifecycleInterceptor} adapter wiring {@link DocumentSeriesService} into
 * {@code DataLogicSales} without coupling {@code DataLogicSales} to Document Series persistence.
 * <p>
 * Runs at {@link #order()} = {@code 10} inside the checkout {@link com.openbravo.data.loader.Transaction}:
 * <ul>
 *   <li>{@link #beforeSave}: Atomically allocates {@code doc_series_id}, {@code doc_type}, and
 *       {@code doc_number} (with idempotency guard and graceful fallback when no series exists).</li>
 *   <li>{@link #afterSave}: Persists attached {@link TicketReference} links (e.g. Ticket Preview → Invoice).</li>
 *   <li>{@link #afterLoad}: Hydrates {@link TicketReference} links on loaded tickets.</li>
 *   <li>{@link #beforeDelete}: Cleans up {@code ticket_references} rows prior to deleting {@code tickets}.</li>
 * </ul>
 */
public class DocumentSeriesTicketInterceptor implements TicketLifecycleInterceptor {

    public static final int ORDER = 10;

    private final DocumentSeriesService seriesService;

    public DocumentSeriesTicketInterceptor(DocumentSeriesService seriesService) {
        this.seriesService = Objects.requireNonNull(seriesService, "seriesService must not be null");
    }

    @Override
    public int order() {
        return ORDER;
    }

    @Override
    public void beforeSave(TicketInfo ticket, String location) throws BasicException {
        if (ticket.getDocNumber() != null && !ticket.getDocNumber().isBlank()) {
            return;
        }
        String resolvedDocType = resolveDocumentType(ticket);
        if (resolvedDocType == null) {
            return;
        }
        var cmd = new AllocateDocumentNumberCommand(
                resolvedDocType,
                DocumentSeriesInfo.DEFAULT_COMPANY,
                location,
                ticket.getHost(),
                ticket.getFinalizedAt(),
                ZoneId.systemDefault()
        );
        var maybeIssued = seriesService.tryAllocateNext(cmd);
        if (maybeIssued.isPresent()) {
            IssuedDocumentNumber issued = maybeIssued.get();
            ticket.setDocSeriesId(issued.seriesId());
            ticket.setDocType(issued.docType());
            ticket.setDocNumber(issued.formattedNumber());
        }
    }

    @Override
    public void afterSave(TicketInfo ticket, TicketSnapshot snapshot, String location) throws BasicException {
        List<TicketReference> refs = ticket.getTicketReferences();
        if (refs.isEmpty()) {
            return;
        }
        for (TicketReference ref : refs) {
            TicketReference normalized = ticket.getId().equals(ref.ticketId())
                    ? ref
                    : new TicketReference(
                            ref.id(),
                            ticket.getId(),
                            ref.refTicketId(),
                            ref.refDocType(),
                            ref.refDocNumber(),
                            ref.refDocDate(),
                            ref.relationType(),
                            ref.createdAt());
            seriesService.addTicketReference(normalized);
        }
    }

    @Override
    public void afterLoad(TicketInfo ticket) throws BasicException {
        List<TicketReference> references = seriesService.findTicketReferences(ticket.getId());
        if (!references.isEmpty()) {
            ticket.setTicketReferences(references);
        }
    }

    @Override
    public void beforeDelete(TicketInfo ticket, String location) throws BasicException {
        seriesService.deleteTicketReferences(ticket.getId());
    }

    static String resolveDocumentType(TicketInfo ticket) {
        if (ticket.getDocType() != null && !ticket.getDocType().isBlank()) {
            return ticket.getDocType().trim();
        }
        return switch (ticket.getTicketType()) {
            case TicketInfo.RECEIPT_NORMAL -> {
                boolean hasCustomerTaxId = ticket.getCustomer() != null
                        && ticket.getCustomer().getTaxid() != null
                        && !ticket.getCustomer().getTaxid().isBlank();
                yield hasCustomerTaxId
                        ? DocumentType.SALE_INVOICE.code()
                        : DocumentType.SALE_SIMPLIFIED.code();
            }
            case TicketInfo.RECEIPT_REFUND -> DocumentType.SALE_CREDIT_NOTE.code();
            case TicketInfo.RECEIPT_PAYMENT -> DocumentType.TREASURY_RECEIPT.code();
            case TicketInfo.RECEIPT_PREVIEW -> DocumentType.SALE_TICKET_PREVIEW.code();
            default -> null;
        };
    }
}
