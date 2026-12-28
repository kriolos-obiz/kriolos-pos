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
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;

/**
 * In-transaction lifecycle interceptor for ticket persistence operations
 * ({@code saveTicket}, {@code loadTicket}, {@code deleteTicket}).
 * <p>
 * Interceptors execute in ascending {@link #order()} priority inside the exact same
 * physical database {@link com.openbravo.data.loader.Transaction} as {@link DataLogicSales},
 * guaranteeing ACID atomicity and rollback without coupling {@link DataLogicSales} to
 * cross-cutting modules such as Document Number Series, Audit Journal, Fiscal Plugins, or Outbox.
 */
public interface TicketLifecycleInterceptor {

    /**
     * Execution order (lower values run earlier).
     * Suggested ranges: 10 = Document Number Series, 40 = Fiscal Security, 50 = Audit Journal, 60 = Outbox.
     */
    default int order() {
        return 100;
    }

    /**
     * Invoked inside the checkout {@code Transaction} <em>before</em> {@code TicketSnapshotFactory}
     * and {@code INSERT INTO tickets}. Suitable for document number allocation and pre-save validation.
     */
    default void beforeSave(TicketInfo ticket, String location) throws BasicException {
    }

    /**
     * Invoked inside the checkout {@code Transaction} <em>after</em> {@code tickets}, lines, payments,
     * taxes, and security records are inserted. Suitable for saving references, audit journal entries,
     * and outbox events.
     */
    default void afterSave(TicketInfo ticket, TicketSnapshot snapshot, String location) throws BasicException {
    }

    /**
     * Invoked after {@code loadTicket} / {@code loadLastTicket} hydrates core ticket fields.
     */
    default void afterLoad(TicketInfo ticket) throws BasicException {
    }

    /**
     * Invoked inside the {@code deleteTicket} {@code Transaction} <em>before</em> deleting the row from
     * {@code tickets}, allowing child tables with {@code ON DELETE RESTRICT} FKs to clean up or audit.
     */
    default void beforeDelete(TicketInfo ticket, String location) throws BasicException {
    }
}
