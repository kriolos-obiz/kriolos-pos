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

import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.sales.TicketLifecycleInterceptor;
import com.openbravo.pos.spi.journal.JournalEventType;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.RecordJournalEventCommand;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import java.time.Instant;
import java.util.Objects;

/**
 * {@link TicketLifecycleInterceptor} ({@code order = 50}) that synchronously records critical
 * financial milestones ({@code Sales.OrderCompleted}, {@code Sales.PaymentTendered},
 * {@code Sales.OrderDeleted}) inside {@code DataLogicSales}'s active ACID transaction.
 * <p>
 * When the supplied {@link JournalService} is disabled ({@link JournalService#isEnabled()} == {@code false},
 * e.g. {@code NoOpJournalService}), all callbacks return immediately with zero overhead.
 */
public class AuditJournalTicketInterceptor implements TicketLifecycleInterceptor {

    public static final int ORDER = 50;

    private final JournalService journalService;

    public AuditJournalTicketInterceptor(JournalService journalService) {
        this.journalService = Objects.requireNonNull(journalService, "journalService must not be null");
    }

    @Override
    public int order() {
        return ORDER;
    }

    @Override
    public void afterSave(TicketInfo ticket, TicketSnapshot snapshot, String location) {
        if (!journalService.isEnabled()) {
            return;
        }
        String userId = ticket.getUser() != null ? ticket.getUser().getId() : "SYSTEM";
        String terminalId = ticket.getHost() != null ? ticket.getHost() : "UNKNOWN";
        Instant ts = ticket.getFinalizedAt() != null ? ticket.getFinalizedAt() : Instant.now();

        for (PaymentInfo payment : ticket.getPayments()) {
            String payPayload = "{\"orderId\":\"" + escape(ticket.getId())
                    + "\",\"paymentMethod\":\"" + escape(payment.getName())
                    + "\",\"amount\":" + payment.getTotal()
                    + ",\"tendered\":" + payment.getPaid() + "}";
            journalService.record(new RecordJournalEventCommand(
                    null,
                    JournalEventType.SALES_PAYMENT_TENDERED.code(),
                    ts,
                    userId,
                    terminalId,
                    location,
                    ticket.getId(),
                    payPayload));
        }

        String docNum = ticket.getDocNumber() != null ? ticket.getDocNumber() : ticket.printId();
        String completedPayload = "{\"orderId\":\"" + escape(ticket.getId())
                + "\",\"ticketType\":" + ticket.getTicketType()
                + ",\"docNumber\":\"" + escape(docNum)
                + "\",\"grandTotal\":" + (snapshot.total() != null ? snapshot.total().toPlainString() : "0") + "}";
        journalService.record(new RecordJournalEventCommand(
                null,
                JournalEventType.SALES_ORDER_COMPLETED.code(),
                ts,
                userId,
                terminalId,
                location,
                ticket.getId(),
                completedPayload));
    }

    @Override
    public void beforeDelete(TicketInfo ticket, String location) {
        if (!journalService.isEnabled()) {
            return;
        }
        String userId = ticket.getUser() != null ? ticket.getUser().getId() : "SYSTEM";
        String terminalId = ticket.getHost() != null ? ticket.getHost() : "UNKNOWN";
        String docNum = ticket.getDocNumber() != null ? ticket.getDocNumber() : ticket.printId();
        String payload = "{\"orderId\":\"" + escape(ticket.getId())
                + "\",\"docNumber\":\"" + escape(docNum) + "\"}";
        journalService.record(new RecordJournalEventCommand(
                null,
                JournalEventType.SALES_ORDER_DELETED.code(),
                Instant.now(),
                userId,
                terminalId,
                location,
                ticket.getId(),
                payload));
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
