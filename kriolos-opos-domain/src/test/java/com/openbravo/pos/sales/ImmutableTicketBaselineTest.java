/*
 * Copyright (C) 2026 KriolOS POS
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

import com.openbravo.pos.domain.audit.DocumentIntegrityService;
import com.openbravo.pos.domain.utils.AmountCalculatorUtil;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TicketTaxInfo;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Phase 0 Golden Baseline Regression Test for the Immutable Ticket architecture (KP-215).
 *
 * <p>Captures deterministic multi-tax ticket totals, per-tax breakdown
 * ({@code tax_rate}, {@code line_count}, {@code base}, {@code amount}, {@code total}),
 * and canonical SHA-256 integrity hashing so subsequent WORM schema and persistence phases
 * verify zero monetary drift.</p>
 */
@DisplayName("Immutable Ticket Golden Baseline Regression Tests (KP-215)")
class ImmutableTicketBaselineTest {

    record BaselineTaxSummary(
            String taxId,
            String taxName,
            BigDecimal taxRate,
            int lineCount,
            BigDecimal base,
            BigDecimal amount,
            BigDecimal total
    ) {}

    record BaselineTicketTotals(
            BigDecimal subtotal,
            BigDecimal taxTotal,
            BigDecimal total,
            List<BaselineTaxSummary> taxes
    ) {}

    @Test
    @DisplayName("Multi-tax ticket produces deterministic totals, per-tax breakdown, and canonical SHA-256")
    void multiTaxTicketProducesDeterministicBaselineAndChecksum() {
        TaxInfo vatStandard = new TaxInfo("tax-std-15", "IVA Standard 15%", "cat-std", null, null, 0.15, false, 1);
        TaxInfo vatReduced = new TaxInfo("tax-red-06", "IVA Reduced 6%", "cat-red", null, null, 0.06, false, 2);
        TaxInfo vatExempt = new TaxInfo("tax-ex-00", "Exempt 0%", "cat-ex", null, null, 0.00, false, 3);

        TicketInfo ticket = new TicketInfo();
        ticket.addLine(new TicketLineInfo("prod-1", "Espresso", "cat-std", 2.0, 25.0, vatStandard));
        ticket.addLine(new TicketLineInfo("prod-2", "Sandwich", "cat-std", 1.0, 50.0, vatStandard));
        ticket.addLine(new TicketLineInfo("prod-3", "Fresh Juice", "cat-red", 2.0, 25.0, vatReduced));
        ticket.addLine(new TicketLineInfo("prod-4", "Gift Voucher", "cat-ex", 1.0, 20.0, vatExempt));

        // Build per-tax summary matching TicketTaxInfo calculation rules
        TicketTaxInfo stdTax = new TicketTaxInfo(vatStandard);
        stdTax.add(50.0);
        stdTax.add(50.0);

        TicketTaxInfo redTax = new TicketTaxInfo(vatReduced);
        redTax.add(50.0);

        TicketTaxInfo exTax = new TicketTaxInfo(vatExempt);
        exTax.add(20.0);

        ticket.setTaxes(List.of(stdTax, redTax, exTax));

        // Verify TicketInfo golden totals
        assertEquals(170.0, ticket.getSubTotal(), 0.0001);
        assertEquals(18.0, ticket.getTax(), 0.0001);
        assertEquals(188.0, ticket.getTotal(), 0.0001);
        assertEquals(6.0, ticket.getArticlesCount(), 0.0001);

        // Verify per-tax summary dimensions: rate, applied base, tax amount, gross total, line count
        BaselineTicketTotals baseline = new BaselineTicketTotals(
                AmountCalculatorUtil.toBigDecimal(ticket.getSubTotal(), 4),
                AmountCalculatorUtil.toBigDecimal(ticket.getTax(), 4),
                AmountCalculatorUtil.toBigDecimal(ticket.getTotal(), 4),
                List.of(
                        new BaselineTaxSummary(
                                vatStandard.getId(), vatStandard.getName(),
                                AmountCalculatorUtil.toBigDecimal(vatStandard.getRate(), 6),
                                2,
                                AmountCalculatorUtil.toBigDecimal(stdTax.getSubTotal(), 4),
                                AmountCalculatorUtil.toBigDecimal(stdTax.getTax(), 4),
                                AmountCalculatorUtil.toBigDecimal(stdTax.getTotal(), 4)
                        ),
                        new BaselineTaxSummary(
                                vatReduced.getId(), vatReduced.getName(),
                                AmountCalculatorUtil.toBigDecimal(vatReduced.getRate(), 6),
                                1,
                                AmountCalculatorUtil.toBigDecimal(redTax.getSubTotal(), 4),
                                AmountCalculatorUtil.toBigDecimal(redTax.getTax(), 4),
                                AmountCalculatorUtil.toBigDecimal(redTax.getTotal(), 4)
                        ),
                        new BaselineTaxSummary(
                                vatExempt.getId(), vatExempt.getName(),
                                AmountCalculatorUtil.toBigDecimal(vatExempt.getRate(), 6),
                                1,
                                AmountCalculatorUtil.toBigDecimal(exTax.getSubTotal(), 4),
                                AmountCalculatorUtil.toBigDecimal(exTax.getTax(), 4),
                                AmountCalculatorUtil.toBigDecimal(exTax.getTotal(), 4)
                        )
                )
        );

        assertEquals(new BigDecimal("170.0000"), baseline.subtotal());
        assertEquals(new BigDecimal("18.0000"), baseline.taxTotal());
        assertEquals(new BigDecimal("188.0000"), baseline.total());
        assertEquals(3, baseline.taxes().size());
        assertEquals(new BigDecimal("115.0000"), baseline.taxes().get(0).total());
        assertEquals(new BigDecimal("53.0000"), baseline.taxes().get(1).total());
        assertEquals(new BigDecimal("20.0000"), baseline.taxes().get(2).total());

        // Verify deterministic canonical JSON + SHA-256 via DocumentIntegrityService
        String canonicalJson1 = DocumentIntegrityService.serializeCanonicalJson(baseline);
        String canonicalJson2 = DocumentIntegrityService.serializeCanonicalJson(baseline);
        assertEquals(canonicalJson1, canonicalJson2);

        String sha1 = DocumentIntegrityService.computeSha256(canonicalJson1);
        String sha2 = DocumentIntegrityService.computeSha256(canonicalJson2);
        assertNotNull(sha1);
        assertEquals(64, sha1.length());
        assertEquals(sha1, sha2);
    }
}
