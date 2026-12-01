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
package com.openbravo.pos.ticket.immutable;

import com.openbravo.pos.customers.CustomerInfoExt;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Immutable 1:0..1 customer snapshot at checkout time (maps to {@code ticketcustomers} v5.1.0).
 * Preserves customer fiscal identity, address, VIP status, and discount even if master customer
 * data is later modified or anonymized.
 */
public record TicketCustomerSnapshot(
        String ticketId,
        String customerId,
        String searchKey,
        String taxId,
        String name,
        String taxCategoryId,
        String taxCategoryName,
        String card,
        String address,
        String address2,
        String postal,
        String city,
        String region,
        String country,
        String email,
        String phone,
        boolean vip,
        BigDecimal discount
) {
    public TicketCustomerSnapshot {
        Objects.requireNonNull(ticketId, "ticketId must not be null");
    }

    /**
     * Captures an immutable snapshot from a mutable {@link CustomerInfoExt}.
     *
     * @param ticketId owning ticket UUID
     * @param customer mutable customer entity
     * @param taxCategoryName resolved customer tax category display name (nullable)
     * @return immutable {@code TicketCustomerSnapshot}
     */
    public static TicketCustomerSnapshot from(String ticketId, CustomerInfoExt customer, String taxCategoryName) {
        Objects.requireNonNull(ticketId, "ticketId must not be null");
        Objects.requireNonNull(customer, "customer must not be null");
        BigDecimal discountDecimal = customer.getDiscount() == null
                ? null
                : BigDecimal.valueOf(customer.getDiscount()).setScale(6, RoundingMode.HALF_UP);
        return new TicketCustomerSnapshot(
                ticketId,
                customer.getId(),
                customer.getSearchkey(),
                customer.getTaxid(),
                customer.getName(),
                customer.getTaxCustCategoryID(),
                taxCategoryName,
                customer.getCard(),
                customer.getAddress(),
                customer.getAddress2(),
                customer.getPostal(),
                customer.getCity(),
                customer.getRegion(),
                customer.getCountry(),
                customer.getEmail(),
                customer.getPhone(),
                customer.isVIP(),
                discountDecimal
        );
    }
}
