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
package com.openbravo.pos.ticket.security;

/**
 * Pluggable Service Provider Interface (SPI) for generating and verifying immutable ticket
 * security records in {@code ticketsecurity}.
 * <p>
 * Implementations may target global WORM tamper-evidence ({@code GLOBAL} / {@code WORM_SHA256})
 * or country/region-specific fiscal authorities (e.g., {@code CV} / {@code CV_EFATURA},
 * {@code PT} / {@code PT_SAFT_RSA}, {@code DE} / {@code DE_TSE}).
 */
public interface TicketSecurityProvider {

    /**
     * ISO country/region code or {@code "GLOBAL"} for universal schemes.
     */
    String regionCode();

    /**
     * Unique security scheme identifier (e.g., {@code "WORM_SHA256"}, {@code "CV_EFATURA"}).
     */
    String scheme();

    /**
     * Generates an immutable {@link TicketSecurityRecord} for the given context.
     */
    TicketSecurityRecord sign(TicketSecurityContext context);

    /**
     * Verifies that an existing {@link TicketSecurityRecord} matches the given ticket context.
     */
    boolean verify(TicketSecurityContext context, TicketSecurityRecord record);
}
