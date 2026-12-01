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

import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TicketTaxInfo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure domain factory that converts a {@link TicketInfo} into an immutable {@link TicketSnapshot}
 * with deterministic ordering for canonical serialization and cryptographic sealing.
 */
public final class TicketSnapshotFactory {

    private static final int AMOUNT_SCALE = 4;
    private static final int RATE_SCALE = 6;

    private TicketSnapshotFactory() {
        // Utility class
    }

    /**
     * Builds an immutable {@link TicketSnapshot} from a {@link TicketInfo}.
     *
     * @param ticket source ticket
     * @return immutable {@link TicketSnapshot}
     */
    public static TicketSnapshot fromTicket(TicketInfo ticket) {
        return fromTicket(ticket, Map.of(), Map.of(), null);
    }

    /**
     * Builds an immutable {@link TicketSnapshot} from a {@link TicketInfo} with optional
     * lookup maps for product category names, tax category names, and customer tax category name.
     *
     * @param ticket source ticket
     * @param productCategoryNames map of productCategoryId -> category display name
     * @param taxCategoryNames map of taxCategoryId -> tax category display name
     * @param customerTaxCategoryName display name of customer's tax category (nullable)
     * @return immutable {@link TicketSnapshot}
     */
    public static TicketSnapshot fromTicket(
            TicketInfo ticket,
            Map<String, String> productCategoryNames,
            Map<String, String> taxCategoryNames,
            String customerTaxCategoryName) {
        Objects.requireNonNull(ticket, "ticket must not be null");
        Map<String, String> prodCatMap = productCategoryNames == null ? Map.of() : productCategoryNames;
        Map<String, String> taxCatMap = taxCategoryNames == null ? Map.of() : taxCategoryNames;

        String ticketId = Objects.requireNonNull(ticket.getId(), "ticket.id must not be null");
        List<TicketLineSnapshot> lineSnapshots = new ArrayList<>();
        Map<String, TaxAccumulator> taxAccumulators = new LinkedHashMap<>();

        List<TicketLineInfo> sourceLines = ticket.getLines() == null ? List.of() : ticket.getLines();
        for (int i = 0; i < sourceLines.size(); i++) {
            TicketLineInfo line = sourceLines.get(i);
            TaxInfo tax = line.getTaxInfo();
            String prodCatId = line.getProductCategoryID();
            String prodCatName = line.getProductCategoryName() != null
                    ? line.getProductCategoryName()
                    : (prodCatId != null ? prodCatMap.get(prodCatId) : null);

            String taxId = tax != null ? tax.getId() : null;
            String taxName = tax != null ? tax.getName() : null;
            String taxCatId = tax != null ? tax.getTaxCategoryID() : line.getProductTaxCategoryID();
            String taxCatName = line.getTaxCategoryName() != null
                    ? line.getTaxCategoryName()
                    : (taxCatId != null ? taxCatMap.get(taxCatId) : null);
            BigDecimal taxRate = scaleRate(tax != null ? tax.getRate() : 0.0);
            boolean taxCascade = tax != null && tax.isCascade();
            Integer taxOrder = tax != null ? tax.getOrder() : null;

            BigDecimal lineSub = scaleAmount(line.getSubValue());
            BigDecimal lineTax = scaleAmount(line.getTax());
            BigDecimal lineTotal = scaleAmount(line.getValue());
            BigDecimal priceBuy = line.getProductPriceBuy() != null ? scaleAmount(line.getProductPriceBuy()) : null;

            lineSnapshots.add(new TicketLineSnapshot(
                    ticketId,
                    i,
                    line.getProductID(),
                    line.getProductAttSetInstId(),
                    line.getProductReference(),
                    line.getProductCode(),
                    line.getProductName(),
                    prodCatId,
                    prodCatName,
                    priceBuy,
                    line.isProductService(),
                    scaleAmount(line.getMultiply()),
                    scaleAmount(line.getPrice()),
                    taxId,
                    taxName,
                    taxCatId,
                    taxCatName,
                    taxRate,
                    taxCascade,
                    taxOrder,
                    lineSub,
                    lineTax,
                    lineTotal
            ));

            if (tax != null && tax.getId() != null) {
                TaxAccumulator acc = taxAccumulators.computeIfAbsent(
                        tax.getId(),
                        k -> new TaxAccumulator(tax, taxCatName)
                );
                acc.addLine(line.getSubValue(), line.getTax());
            }
        }

        List<TicketTaxSnapshot> taxSnapshots = buildTaxSnapshots(ticket, ticketId, taxAccumulators, taxCatMap);

        TicketCustomerSnapshot customerSnapshot = ticket.getCustomer() == null
                ? null
                : TicketCustomerSnapshot.from(ticketId, ticket.getCustomer(), customerTaxCategoryName);

        Instant dateNew = ticket.getDate() != null ? ticket.getDate().toInstant() : null;
        Instant finalizedAt = ticket.getFinalizedAt() != null ? ticket.getFinalizedAt() : dateNew;

        String personId = ticket.getUser() != null ? ticket.getUser().getId() : null;
        String personName = ticket.getUser() != null ? ticket.getUser().getName() : null;

        return new TicketSnapshot(
                ticketId,
                ticket.getTicketType(),
                ticket.getTicketId(),
                ticket.getTicketStatus(),
                ticket.getActiveCash(),
                dateNew,
                ticket.getHost(),
                personId,
                personName,
                scaleAmount(ticket.getSubTotal()),
                scaleAmount(ticket.getTax()),
                scaleAmount(ticket.getDiscountTotal()),
                scaleAmount(ticket.getTotal()),
                scaleAmount(ticket.getArticlesCount()),
                ticket.getCurrencyCode(),
                ticket.getDocSeriesId(),
                ticket.getDocType(),
                ticket.getDocNumber(),
                ticket.getParentTicketId(),
                finalizedAt,
                customerSnapshot,
                lineSnapshots,
                taxSnapshots
        );
    }

    private static List<TicketTaxSnapshot> buildTaxSnapshots(
            TicketInfo ticket,
            String ticketId,
            Map<String, TaxAccumulator> lineAccumulators,
            Map<String, String> taxCatMap) {
        List<TicketTaxSnapshot> result = new ArrayList<>();
        if (ticket.hasTaxesCalculated() && !ticket.getTaxes().isEmpty()) {
            List<TicketTaxInfo> sorted = new ArrayList<>(ticket.getTaxes());
            sorted.sort(Comparator.comparing(t -> t.getTaxInfo() != null && t.getTaxInfo().getId() != null
                    ? t.getTaxInfo().getId() : ""));
            for (TicketTaxInfo tti : sorted) {
                TaxInfo tax = tti.getTaxInfo();
                if (tax == null || tax.getId() == null) {
                    continue;
                }
                TaxAccumulator acc = lineAccumulators.get(tax.getId());
                int lineCount = tti.getLineCount() > 0 ? tti.getLineCount() : (acc != null ? acc.lineCount : 0);
                String taxCatId = tax.getTaxCategoryID();
                String taxCatName = tti.getTaxCategoryName() != null
                        ? tti.getTaxCategoryName()
                        : (taxCatId != null ? taxCatMap.get(taxCatId) : null);
                BigDecimal base = scaleAmount(tti.getSubTotal());
                BigDecimal amount = scaleAmount(tti.getTax());
                BigDecimal total = base.add(amount).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
                result.add(new TicketTaxSnapshot(
                        UUID.nameUUIDFromBytes((ticketId + ":" + tax.getId()).getBytes(StandardCharsets.UTF_8)).toString(),
                        ticketId,
                        tax.getId(),
                        tax.getName() != null ? tax.getName() : tax.getId(),
                        taxCatId,
                        taxCatName,
                        scaleRate(tax.getRate()),
                        tax.isCascade(),
                        tax.getOrder(),
                        lineCount,
                        base,
                        amount,
                        total
                ));
            }
        } else {
            List<TaxAccumulator> sorted = new ArrayList<>(lineAccumulators.values());
            sorted.sort(Comparator.comparing(a -> a.tax.getId()));
            for (TaxAccumulator acc : sorted) {
                BigDecimal base = scaleAmount(acc.base);
                BigDecimal amount = scaleAmount(acc.amount);
                BigDecimal total = base.add(amount).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
                result.add(new TicketTaxSnapshot(
                        UUID.nameUUIDFromBytes((ticketId + ":" + acc.tax.getId()).getBytes(StandardCharsets.UTF_8)).toString(),
                        ticketId,
                        acc.tax.getId(),
                        acc.tax.getName() != null ? acc.tax.getName() : acc.tax.getId(),
                        acc.tax.getTaxCategoryID(),
                        acc.taxCategoryName,
                        scaleRate(acc.tax.getRate()),
                        acc.tax.isCascade(),
                        acc.tax.getOrder(),
                        acc.lineCount,
                        base,
                        amount,
                        total
                ));
            }
        }
        return result;
    }

    private static BigDecimal scaleAmount(double value) {
        return BigDecimal.valueOf(value).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal scaleRate(double value) {
        return BigDecimal.valueOf(value).setScale(RATE_SCALE, RoundingMode.HALF_UP);
    }

    private static final class TaxAccumulator {
        final TaxInfo tax;
        final String taxCategoryName;
        int lineCount;
        double base;
        double amount;

        TaxAccumulator(TaxInfo tax, String taxCategoryName) {
            this.tax = tax;
            this.taxCategoryName = taxCategoryName;
        }

        void addLine(double lineBase, double lineTax) {
            this.lineCount++;
            this.base += lineBase;
            this.amount += lineTax;
        }
    }
}
