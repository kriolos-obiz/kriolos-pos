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
import com.openbravo.pos.ticket.immutable.TicketFinalizedEvent;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshotFactory;
import com.openbravo.pos.ticket.immutable.TicketTaxSnapshot;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TicketSnapshotFactory & Immutable Domain Records Tests (KP-217)")
class TicketSnapshotFactoryTest {

    @Test
    @DisplayName("Captures multi-rate tax summaries (taxRate, lineCount, base, amount, total) and isolates customer mutations")
    void capturesMultiRateTaxSummaryAndIsolatesCustomerMutations() {
        TaxInfo taxStd15 = new TaxInfo("tax-std-15", "IVA Standard 15%", "cat-std", null, null, 0.15, false, 1);
        TaxInfo taxExempt0 = new TaxInfo("tax-exempt-0", "IVA Exempt 0%", "cat-exempt", null, null, 0.00, false, 2);

        CustomerInfoExt customer = new CustomerInfoExt("cust-1");
        customer.setSearchkey("C001");
        customer.setTaxid("NIF-255001122");
        customer.setName("Acme Lda");
        customer.setTaxCustCategoryID("cust-tax-std");
        customer.setAddress("Av. Amilcar Cabral 10");
        customer.setCity("Praia");
        customer.setCountry("CV");
        customer.setEmail("billing@acme.cv");
        customer.setPhone("+238-2610000");
        customer.setisVIP(true);
        customer.setDiscount(0.05);

        Instant finalizedAt = Instant.parse("2026-12-01T20:30:00Z");
        TicketInfo ticket = new TicketInfo();
        ticket.setId("tkt-snap-1");
        ticket.setTicketId(1042);
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setDate(Date.from(finalizedAt));
        ticket.setFinalizedAt(finalizedAt);
        ticket.setActiveCash("cash-shift-1");
        ticket.setHost("POS-01");
        ticket.setUser(new UserInfo("usr-1", "Maria Silva"));
        ticket.setCustomer(customer);
        ticket.setCurrencyCode("CVE");
        ticket.setDocSeriesId("SER-FS-2026");
        ticket.setDocType("sale.simplified");
        ticket.setDocNumber("FS 2026/001042");

        Properties p1 = new Properties();
        p1.setProperty("product.name", "Arabica Coffee");
        p1.setProperty("product.reference", "REF-COF");
        p1.setProperty("product.code", "5601001");
        p1.setProperty("product.price.buy", "25.00");
        p1.setProperty("product.categoryid", "cat-bev");
        TicketLineInfo line1 = new TicketLineInfo("prod-1", 2.0, 50.00, taxStd15, p1);

        Properties p2 = new Properties();
        p2.setProperty("product.name", "Espresso Shot");
        p2.setProperty("product.reference", "REF-ESP");
        p2.setProperty("product.code", "5601002");
        p2.setProperty("product.price.buy", "10.00");
        p2.setProperty("product.categoryid", "cat-bev");
        TicketLineInfo line2 = new TicketLineInfo("prod-2", 1.0, 20.00, taxStd15, p2);

        Properties p3 = new Properties();
        p3.setProperty("product.name", "Mineral Water");
        p3.setProperty("product.reference", "REF-WAT");
        p3.setProperty("product.code", "5601003");
        p3.setProperty("product.price.buy", "15.00");
        p3.setProperty("product.categoryid", "cat-bev");
        TicketLineInfo line3 = new TicketLineInfo("prod-3", 2.0, 25.00, taxExempt0, p3);

        ticket.addLine(line1);
        ticket.addLine(line2);
        ticket.addLine(line3);

        TicketTaxInfo ttiStd = new TicketTaxInfo(taxStd15);
        ttiStd.add(100.00);
        ttiStd.add(20.00);
        TicketTaxInfo ttiExempt = new TicketTaxInfo(taxExempt0);
        ttiExempt.add(50.00);
        ticket.setTaxes(List.of(ttiStd, ttiExempt));

        TicketSnapshot snapshot = TicketSnapshotFactory.fromTicket(
                ticket,
                Map.of("cat-bev", "Beverages"),
                Map.of("cat-std", "Standard VAT", "cat-exempt", "Exempt VAT"),
                "Standard Customer Tax"
        );

        // Mutate original customer after snapshot creation to prove isolation
        customer.setName("Renamed Corp");
        customer.setTaxid("NIF-999999999");

        assertEquals("tkt-snap-1", snapshot.id());
        assertEquals("FS 2026/001042", snapshot.docNumber());
        assertEquals("FS 2026/001042", ticket.printDocNumber());
        assertEquals(new BigDecimal("170.0000"), snapshot.subtotal());
        assertEquals(new BigDecimal("18.0000"), snapshot.taxTotal());
        assertEquals(new BigDecimal("188.0000"), snapshot.total());
        assertEquals(3, snapshot.lines().size());
        assertEquals("Beverages", snapshot.lines().get(0).productCategoryName());
        assertEquals(new BigDecimal("25.0000"), snapshot.lines().get(0).productPriceBuy());

        assertEquals(2, snapshot.taxes().size());
        TicketTaxSnapshot exemptSnap = snapshot.taxes().stream()
                .filter(t -> "tax-exempt-0".equals(t.taxId())).findFirst().orElseThrow();
        TicketTaxSnapshot stdSnap = snapshot.taxes().stream()
                .filter(t -> "tax-std-15".equals(t.taxId())).findFirst().orElseThrow();

        assertEquals(new BigDecimal("0.150000"), stdSnap.taxRate());
        assertEquals(2, stdSnap.lineCount());
        assertEquals(new BigDecimal("120.0000"), stdSnap.base());
        assertEquals(new BigDecimal("18.0000"), stdSnap.amount());
        assertEquals(new BigDecimal("138.0000"), stdSnap.total());
        assertEquals("Standard VAT", stdSnap.taxCategoryName());

        assertEquals(new BigDecimal("0.000000"), exemptSnap.taxRate());
        assertEquals(1, exemptSnap.lineCount());
        assertEquals(new BigDecimal("50.0000"), exemptSnap.base());
        assertEquals(new BigDecimal("0.0000"), exemptSnap.amount());
        assertEquals(new BigDecimal("50.0000"), exemptSnap.total());

        TicketCustomerSnapshot custSnap = snapshot.customer();
        assertNotNull(custSnap);
        assertEquals("Acme Lda", custSnap.name());
        assertEquals("NIF-255001122", custSnap.taxId());
        assertEquals("Standard Customer Tax", custSnap.taxCategoryName());
        assertTrue(custSnap.vip());
        assertEquals(new BigDecimal("0.050000"), custSnap.discount());

        TicketFinalizedEvent event = new TicketFinalizedEvent(
                snapshot.id(), snapshot.docSeriesId(), snapshot.docNumber(),
                finalizedAt, "abc123", snapshot
        );
        assertEquals(snapshot.id(), event.ticketId());
        assertEquals(snapshot, event.snapshot());
    }
}
