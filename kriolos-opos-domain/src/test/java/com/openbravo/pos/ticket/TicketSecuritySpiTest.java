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
package com.openbravo.pos.ticket;

import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.ticket.immutable.TicketCustomerSnapshot;
import com.openbravo.pos.ticket.immutable.TicketLineSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshotFactory;
import com.openbravo.pos.ticket.security.TicketSecurityContext;
import com.openbravo.pos.ticket.security.TicketSecurityProvider;
import com.openbravo.pos.ticket.security.TicketSecurityRecord;
import com.openbravo.pos.ticket.security.TicketSecurityRegistry;
import com.openbravo.pos.ticket.security.WormSha256SecurityProvider;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TicketSecurityProvider SPI & Tamper Detection Tests (KP-217)")
class TicketSecuritySpiTest {

    private static TicketSnapshot buildSampleSnapshot(String ticketId) {
        TaxInfo tax15 = new TaxInfo("tax-15", "IVA 15%", "cat-std", null, null, 0.15, false, 1);
        CustomerInfoExt customer = new CustomerInfoExt("cust-1");
        customer.setName("Maria Mendes");
        customer.setTaxid("NIF-100200300");

        Instant ts = Instant.parse("2026-12-01T20:00:00Z");
        TicketInfo ticket = new TicketInfo();
        ticket.setId(ticketId);
        ticket.setTicketId(500);
        ticket.setDate(Date.from(ts));
        ticket.setFinalizedAt(ts);
        ticket.setActiveCash("cash-1");
        ticket.setHost("POS-01");
        ticket.setUser(new UserInfo("u-1", "Cashier A"));
        ticket.setCustomer(customer);
        ticket.setCurrencyCode("CVE");
        ticket.setDocSeriesId("SER-FS-2026");
        ticket.setDocNumber("FS 2026/000500");

        Properties props = new Properties();
        props.setProperty("product.name", "Coffee Beans");
        ticket.addLine(new TicketLineInfo("prod-1", 2.0, 50.00, tax15, props));
        return TicketSnapshotFactory.fromTicket(ticket);
    }

    @Test
    @DisplayName("WormSha256SecurityProvider produces deterministic 64-hex SHA-256 chain hashes")
    void wormSha256IsDeterministicAndChainsPrevHash() {
        WormSha256SecurityProvider provider = new WormSha256SecurityProvider();
        TicketSnapshot snap1 = buildSampleSnapshot("tkt-1");
        TicketSecurityContext ctx1 = TicketSecurityContext.of(snap1, null);

        TicketSecurityRecord rec1a = provider.sign(ctx1);
        TicketSecurityRecord rec1b = provider.sign(ctx1);

        assertEquals(64, rec1a.hashValue().length());
        assertEquals(rec1a.hashValue(), rec1b.hashValue());
        assertEquals(WormSha256SecurityProvider.GENESIS_HASH, rec1a.prevHash());
        assertEquals("GLOBAL", rec1a.regionCode());
        assertEquals("WORM_SHA256", rec1a.scheme());
        assertEquals("SHA-256", rec1a.algorithm());
        assertNotNull(rec1a.signedPayload());
        assertTrue(provider.verify(ctx1, rec1a));

        // Chain second ticket onto first hash
        TicketSnapshot snap2 = buildSampleSnapshot("tkt-2");
        TicketSecurityContext ctx2 = TicketSecurityContext.of(snap2, rec1a.hashValue());
        TicketSecurityRecord rec2 = provider.sign(ctx2);

        assertEquals(rec1a.hashValue(), rec2.prevHash());
        assertNotEquals(rec1a.hashValue(), rec2.hashValue());
        assertTrue(provider.verify(ctx2, rec2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNIT_PRICE", "TAX_RATE", "CUSTOMER_TAXID", "PREV_HASH"})
    @DisplayName("WormSha256SecurityProvider rejects tampered ticket payloads or broken chains")
    void rejectsTamperedTicketOrChain(String tamperVector) {
        WormSha256SecurityProvider provider = new WormSha256SecurityProvider();
        TicketSnapshot original = buildSampleSnapshot("tkt-tamper");
        TicketSecurityContext origCtx = TicketSecurityContext.of(original, "prev-hash-001");
        TicketSecurityRecord record = provider.sign(origCtx);

        TicketSecurityContext tamperedCtx = switch (tamperVector) {
            case "UNIT_PRICE" -> {
                TicketLineSnapshot line = original.lines().get(0);
                TicketLineSnapshot alteredLine = new TicketLineSnapshot(
                        line.ticketId(), line.lineNumber(), line.productId(), line.attributeSetInstanceId(),
                        line.productReference(), line.productCode(), line.productName(),
                        line.productCategoryId(), line.productCategoryName(), line.productPriceBuy(),
                        line.productIsService(), line.units(), new BigDecimal("49.9900"),
                        line.taxId(), line.taxName(), line.taxCategoryId(), line.taxCategoryName(),
                        line.taxRate(), line.taxRateCascade(), line.taxRateOrder(),
                        line.lineSubtotal(), line.lineTax(), line.lineTotal()
                );
                yield TicketSecurityContext.of(withLines(original, List.of(alteredLine)), "prev-hash-001");
            }
            case "TAX_RATE" -> {
                TicketLineSnapshot line = original.lines().get(0);
                TicketLineSnapshot alteredLine = new TicketLineSnapshot(
                        line.ticketId(), line.lineNumber(), line.productId(), line.attributeSetInstanceId(),
                        line.productReference(), line.productCode(), line.productName(),
                        line.productCategoryId(), line.productCategoryName(), line.productPriceBuy(),
                        line.productIsService(), line.units(), line.unitPrice(),
                        line.taxId(), line.taxName(), line.taxCategoryId(), line.taxCategoryName(),
                        new BigDecimal("0.200000"), line.taxRateCascade(), line.taxRateOrder(),
                        line.lineSubtotal(), line.lineTax(), line.lineTotal()
                );
                yield TicketSecurityContext.of(withLines(original, List.of(alteredLine)), "prev-hash-001");
            }
            case "CUSTOMER_TAXID" -> {
                TicketCustomerSnapshot c = original.customer();
                TicketCustomerSnapshot alteredCust = new TicketCustomerSnapshot(
                        c.ticketId(), c.customerId(), c.searchKey(), "NIF-TAMPERED", c.name(),
                        c.taxCategoryId(), c.taxCategoryName(), c.card(), c.address(), c.address2(),
                        c.postal(), c.city(), c.region(), c.country(), c.email(), c.phone(), c.vip(), c.discount()
                );
                yield TicketSecurityContext.of(withCustomer(original, alteredCust), "prev-hash-001");
            }
            case "PREV_HASH" -> TicketSecurityContext.of(original, "prev-hash-TAMPERED");
            default -> throw new IllegalArgumentException("Unknown tamperVector: " + tamperVector);
        };

        assertFalse(provider.verify(tamperedCtx, record),
                "Verification must fail for tamper vector: " + tamperVector);
    }

    @Test
    @DisplayName("TicketSecurityRegistry supports multi-region provider coexistence and rejects duplicate schemes")
    void registrySupportsMultiRegionProvidersAndRejectsDuplicates() {
        TicketSecurityProvider cvEfaturaMock = new TicketSecurityProvider() {
            @Override
            public String regionCode() {
                return "CV";
            }

            @Override
            public String scheme() {
                return "CV_EFATURA";
            }

            @Override
            public TicketSecurityRecord sign(TicketSecurityContext context) {
                String iud = "CV2026" + context.snapshot().id();
                return new TicketSecurityRecord(
                        "sec-cv-" + context.snapshot().id(),
                        context.snapshot().id(),
                        regionCode(),
                        scheme(),
                        "RSA-SHA256",
                        iud,
                        context.previousHash(),
                        "v1",
                        null,
                        "{\"iud\":\"" + iud + "\"}",
                        Instant.parse("2026-12-01T20:00:00Z")
                );
            }

            @Override
            public boolean verify(TicketSecurityContext context, TicketSecurityRecord record) {
                return ("CV2026" + context.snapshot().id()).equals(record.hashValue());
            }
        };

        TicketSecurityRegistry registry = new TicketSecurityRegistry(
                List.of(new WormSha256SecurityProvider(), cvEfaturaMock)
        );
        TicketSecurityContext ctx = new TicketSecurityContext(
                buildSampleSnapshot("tkt-multi"), null, Map.of("terminal", "POS-01")
        );

        List<TicketSecurityRecord> records = registry.signAll(ctx);
        assertEquals(2, records.size());
        assertEquals("WORM_SHA256", records.get(0).scheme());
        assertEquals("CV_EFATURA", records.get(1).scheme());
        assertTrue(registry.verifyAll(ctx, records));

        assertThrows(IllegalArgumentException.class, () ->
                new TicketSecurityRegistry(List.of(new WormSha256SecurityProvider(), new WormSha256SecurityProvider())));
    }

    private static TicketSnapshot withLines(TicketSnapshot s, List<TicketLineSnapshot> lines) {
        return new TicketSnapshot(
                s.id(), s.ticketType(), s.ticketId(), s.status(), s.money(), s.dateNew(), s.host(),
                s.personId(), s.personName(), s.subtotal(), s.taxTotal(), s.discountTotal(), s.total(),
                s.articlesCount(), s.currencyCode(), s.docSeriesId(), s.docType(), s.docNumber(),
                s.parentTicketId(), s.finalizedAt(), s.customer(), lines, s.taxes()
        );
    }

    private static TicketSnapshot withCustomer(TicketSnapshot s, TicketCustomerSnapshot customer) {
        return new TicketSnapshot(
                s.id(), s.ticketType(), s.ticketId(), s.status(), s.money(), s.dateNew(), s.host(),
                s.personId(), s.personName(), s.subtotal(), s.taxTotal(), s.discountTotal(), s.total(),
                s.articlesCount(), s.currencyCode(), s.docSeriesId(), s.docType(), s.docNumber(),
                s.parentTicketId(), s.finalizedAt(), customer, s.lines(), s.taxes()
        );
    }
}
