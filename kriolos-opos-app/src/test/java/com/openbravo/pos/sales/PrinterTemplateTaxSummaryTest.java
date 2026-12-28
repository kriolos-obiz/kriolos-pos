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

import com.openbravo.basic.AppLocal;
import com.openbravo.pos.docseries.DocumentType;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TicketTaxInfo;
import com.openbravo.pos.ticket.UserInfo;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshotFactory;
import com.openbravo.pos.ticket.immutable.TicketTaxSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that all Printer.*.xml templates render precomputed immutable {@link TicketSnapshot}
 * tax summaries via Velocity without template-side tax calculation or unresolved placeholders (KP-242).
 */
@DisplayName("Printer.*.xml Immutable Tax Summary Rendering Tests (KP-242)")
class PrinterTemplateTaxSummaryTest {

    @Test
    @DisplayName("TicketTaxSnapshot exposes formatted presentation helpers without recalculating")
    void ticketTaxSnapshotFormatsPrecomputedValues() {
        TicketTaxSnapshot snap = new TicketTaxSnapshot(
                "tt-1", "t-1", "tax-15", "IVA 15%", "cat-1", "Standard",
                new BigDecimal("0.150000"), false, 0, 1,
                new BigDecimal("695.6500"), new BigDecimal("104.3500"), new BigDecimal("800.0000"));

        assertEquals("IVA 15%", snap.getTaxName());
        assertEquals("IVA 15%", snap.printTaxName());
        assertFalse(snap.printTaxRate().isBlank());
        assertEquals(snap.printBase(), snap.printSubTotal());
        assertEquals(snap.printAmount(), snap.printTax());
        assertFalse(snap.printBase().isBlank());
        assertFalse(snap.printAmount().isBlank());
        assertFalse(snap.printTotal().isBlank());
    }

    @Test
    @DisplayName("TicketInfo printDocNumber() and printId() return allocated Document Series number with legacy fallback (KP-250)")
    void ticketInfoPrintIdAndPrintDocNumberPreferAllocatedDocNumber() {
        TicketInfo ticket = createSampleTaxedTicket();
        assertEquals("18", ticket.printId(), "Without docNumber, printId() must fall back to legacy ticketId");
        assertEquals("18", ticket.printDocNumber(), "Without docNumber, printDocNumber() must fall back to legacy ticketId");

        ticket.setDocNumber("FR 2026/00001");
        assertEquals("FR 2026/00001", ticket.printDocNumber(), "printDocNumber() must return allocated docNumber");
        assertEquals("FR 2026/00001", ticket.printId(), "printId() must return allocated docNumber for custom template compatibility");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Printer.Ticket.xml",
        "Printer.TicketPreview.xml",
        "Printer.PrintLastTicket.xml",
        "Printer.ReprintTicket.xml",
        "Printer.Ticket.PT_CV.xml",
        "Printer.Ticket.PT_CV_1.xml",
        "Printer.Ticket_A4.xml",
        "Printer.TicketPreview_A4.xml"
    })
    @DisplayName("Velocity renders immutable TicketSnapshot.taxes() cleanly with zero unresolved ${taxline placeholders")
    void velocityRendersImmutableTaxSummaryCleanly(String templateFile) throws Exception {
        String resourcePath = "com/openbravo/pos/templates/" + templateFile;
        String templateXml;
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing template resource on classpath: " + resourcePath);
            templateXml = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertFalse(templateXml.contains("getTaxLine("),
                templateFile + " must not call $ticket.getTaxLine(...) inside the template");
        assertTrue(templateXml.contains("$ticketSnapshot.taxes()"),
                templateFile + " must iterate immutable $ticketSnapshot.taxes()");

        TicketInfo ticket = createSampleTaxedTicket();
        ticket.setDocNumber("FR 2026/00001");
        TicketSnapshot snapshot = TicketSnapshotFactory.fromTicket(ticket);
        assertEquals(1, snapshot.taxes().size(), "Snapshot must contain 1 immutable tax summary row");
        TicketTaxSnapshot expectedTax = snapshot.taxes().get(0);

        ScriptEngine engine = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
        engine.put("ticket", ticket);
        engine.put("ticketSnapshot", snapshot);
        engine.put("taxes", snapshot.taxes());
        engine.put("place", "");
        engine.put("warranty", false);
        engine.put("pickupid", "1");

        String rendered = engine.eval(templateXml).toString();

        assertFalse(rendered.contains("${taxline"),
                templateFile + " rendered unresolved ${taxline placeholder:\n" + rendered);
        assertFalse(rendered.contains("${ticket.printDocNumber()}"),
                templateFile + " rendered unresolved ${ticket.printDocNumber()} placeholder:\n" + rendered);
        assertFalse(rendered.contains("${msg.get("),
                templateFile + " rendered unresolved ${msg.get(...) placeholder:\n" + rendered);
        assertFalse(rendered.contains("** "),
                templateFile + " rendered missing i18n key marker '** ':\n" + rendered);
        assertTrue(rendered.contains("FR 2026/00001"),
                templateFile + " must render allocated Document Series number 'FR 2026/00001'");
        assertTrue(rendered.contains(expectedTax.printTaxName()),
                templateFile + " must render immutable tax name '" + expectedTax.printTaxName() + "'");
        assertTrue(rendered.contains(expectedTax.printBase()),
                templateFile + " must render immutable taxable base '" + expectedTax.printBase() + "'");
        assertTrue(rendered.contains(expectedTax.printAmount()),
                templateFile + " must render immutable tax amount '" + expectedTax.printAmount() + "'");
    }

    @Test
    @DisplayName("Printer templates resolve localized doc type title and $msg keys across EN, PT, and PT-CV (KP-251)")
    void printerTemplatesResolveLocalizedTitlesAcrossEnPtAndPtCv() throws Exception {
        Locale previous = Locale.getDefault();
        try {
            // English (default)
            Locale.setDefault(Locale.ENGLISH);
            AppLocal.reload();
            TicketInfo enTicket = createSampleTaxedTicket();
            enTicket.setDocType(DocumentType.SALE_INVOICE_RECEIPT.code());
            enTicket.setDocNumber("FR 2026/00001");
            assertEquals("Invoice Receipt", enTicket.printDocTypeTitle());
            String enRendered = renderTemplate("Printer.Ticket.xml", enTicket);
            assertTrue(enRendered.contains("Invoice Receipt"));
            assertTrue(enRendered.contains("Receipt:"));
            assertTrue(enRendered.contains("Date:"));
            assertFalse(enRendered.contains("** "));

            // Portuguese (pt)
            Locale.setDefault(Locale.forLanguageTag("pt"));
            AppLocal.reload();
            assertEquals("Fatura-Recibo", enTicket.printDocTypeTitle());
            TicketInfo ptPreview = createSampleTaxedTicket();
            ptPreview.setTicketType(TicketInfo.RECEIPT_PREVIEW);
            ptPreview.setDocType(DocumentType.SALE_TICKET_PREVIEW.code());
            ptPreview.setDocNumber("TP 2026/00001");
            assertEquals("Consulta de Mesa", ptPreview.printDocTypeTitle());
            String ptRendered = renderTemplate("Printer.TicketPreview.xml", ptPreview);
            assertTrue(ptRendered.contains("Consulta de Mesa"));
            assertTrue(ptRendered.contains("Data:"));
            assertFalse(ptRendered.contains("** "));

            // Cabo Verde regional override (pt_CV)
            Locale.setDefault(Locale.forLanguageTag("pt-CV"));
            AppLocal.reload();
            assertEquals("Talão de Venda Eletrónico (TVE)", enTicket.printDocTypeTitle());
            String cvRendered = renderTemplate("Printer.Ticket.xml", enTicket);
            assertTrue(cvRendered.contains("Talão de Venda Eletrónico (TVE)"));
            assertTrue(cvRendered.contains("TVE:"));
            assertTrue(cvRendered.contains("Data:"), "pt_CV must inherit shared keys from pt");
            assertFalse(cvRendered.contains("** "));
        } finally {
            Locale.setDefault(previous);
            AppLocal.reload();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Printer.CloseCash.xml",
        "Printer.CloseCash.Preview.xml",
        "Printer.PartialCash.xml",
        "Printer.CustomerPaid.xml",
        "Printer.CustomerPaid2.xml",
        "Printer.Inventory.xml",
        "Printer.TicketKitchen.xml",
        "Printer.TicketRemote.xml",
        "Printer.Ticket.P1.xml",
        "Printer.Ticket2.xml",
        "Printer.TicketNew.xml",
        "Printer.TicketClose.xml",
        "Printer.TicketTotal.xml"
    })
    @DisplayName("Every $msg.get(...) key used in operational Printer.*.xml templates exists in EN and PT bundles")
    void allMsgKeysInOperationalTemplatesExistInBundles(String templateFile) throws Exception {
        String resourcePath = "com/openbravo/pos/templates/" + templateFile;
        String templateXml;
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing template resource on classpath: " + resourcePath);
            templateXml = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        Pattern keyPattern = Pattern.compile("\\$\\{msg\\.get\\(\"([^\"]+)\"\\)}");
        Matcher matcher = keyPattern.matcher(templateXml);
        Locale previous = Locale.getDefault();
        try {
            int foundKeys = 0;
            while (matcher.find()) {
                foundKeys++;
                String key = matcher.group(1);
                for (Locale loc : List.of(Locale.ENGLISH, Locale.forLanguageTag("pt"))) {
                    Locale.setDefault(loc);
                    AppLocal.reload();
                    String val = AppLocal.getIntString(key);
                    assertNotNull(val, "Null translation for key " + key + " in " + loc);
                    assertFalse(val.startsWith("** "),
                            "Missing translation for key '" + key + "' in locale " + loc + " (template " + templateFile + ")");
                }
            }
            assertTrue(foundKeys > 0, templateFile + " must contain at least one localized $msg.get(...) key");
        } finally {
            Locale.setDefault(previous);
            AppLocal.reload();
        }
    }

    private static String renderTemplate(String templateFile, TicketInfo ticket) throws Exception {
        String resourcePath = "com/openbravo/pos/templates/" + templateFile;
        String templateXml;
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing template resource on classpath: " + resourcePath);
            templateXml = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
        TicketSnapshot snapshot = TicketSnapshotFactory.fromTicket(ticket);
        ScriptEngine engine = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
        engine.put("ticket", ticket);
        engine.put("ticketSnapshot", snapshot);
        engine.put("taxes", snapshot.taxes());
        engine.put("place", "");
        engine.put("warranty", false);
        engine.put("pickupid", "1");
        return engine.eval(templateXml).toString();
    }

    private static TicketInfo createSampleTaxedTicket() {
        TaxInfo iva15 = new TaxInfo("tax-15", "IVA 15%", "taxcat-std", null, null, 0.15, false, 0);

        TicketInfo ticket = new TicketInfo();
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setTicketId(18);
        ticket.setDate(new Date());
        ticket.setHost("dev.pc");
        ticket.setUser(new UserInfo("1", "admin"));

        Properties lineProps = new Properties();
        lineProps.setProperty("product.name", "Costela Cachaco");
        TicketLineInfo line = new TicketLineInfo("prod-1", 1.0, 695.6522, iva15, lineProps);
        ticket.addLine(line);

        TicketTaxInfo taxSummary = new TicketTaxInfo(iva15, "Standard", 1, 695.65, 104.35);
        ticket.setTaxes(List.of(taxSummary));
        return ticket;
    }
}
