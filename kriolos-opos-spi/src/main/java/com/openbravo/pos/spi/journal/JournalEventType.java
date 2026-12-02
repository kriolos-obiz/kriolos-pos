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
package com.openbravo.pos.spi.journal;

import java.util.Arrays;
import java.util.Optional;

/**
 * Standard hierarchical domain event taxonomy ({@code <Context>.<Action>}) for the Audit Journal (#86).
 */
public enum JournalEventType {

    // Sales lifecycle
    SALES_ORDER_CREATED("Sales.OrderCreated"),
    SALES_PRODUCT_ADDED("Sales.ProductAdded"),
    SALES_PRODUCT_QUANTITY_UPDATED("Sales.ProductQuantityUpdated"),
    SALES_PRODUCT_REMOVED("Sales.ProductRemoved"),
    SALES_DISCOUNT_APPLIED("Sales.DiscountApplied"),
    SALES_CUSTOMER_ASSIGNED("Sales.CustomerAssigned"),
    SALES_PAYMENT_TENDERED("Sales.PaymentTendered"),
    SALES_ORDER_COMPLETED("Sales.OrderCompleted"),
    SALES_ORDER_DELETED("Sales.OrderDeleted"),
    SALES_RECEIPT_PRINTED("Sales.ReceiptPrinted"),
    SALES_ORDER_SPLIT("Sales.OrderSplit"),

    // Document Series lifecycle
    DOC_SERIES_CREATED("DocSeries.Created"),
    DOC_SERIES_ACTIVATED("DocSeries.Activated"),
    DOC_SERIES_DEACTIVATED("DocSeries.Deactivated"),
    DOC_SERIES_REGISTERED("DocSeries.Registered"),

    // Security & Hardware
    SECURITY_USER_LOGGED_IN("Security.UserLoggedIn"),
    SECURITY_USER_LOGGED_OUT("Security.UserLoggedOut"),
    CASH_DRAWER_OPENED("CashDrawer.DrawerOpened"),
    HARDWARE_SCALE_WEIGHT_CAPTURED("Hardware.ScaleWeightCaptured");

    private final String code;

    JournalEventType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static Optional<JournalEventType> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String normalized = code.trim();
        return Arrays.stream(values())
                .filter(t -> t.code.equalsIgnoreCase(normalized))
                .findFirst();
    }
}
