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
package com.openbravo.pos.docseries;

import java.util.List;

/**
 * Built-in locale preset providers for Portugal ({@code pt-PT}), Cabo Verde ({@code pt-CV}),
 * and generic international deployments ({@code default}).
 */
public final class BuiltInDocumentSeriesPresets {

    private BuiltInDocumentSeriesPresets() {
    }

    public static List<DocumentSeriesPresetProvider> all() {
        return List.of(
                portugalPreset(),
                caboVerdePreset(),
                defaultPreset()
        );
    }

    /**
     * Portugal ({@code pt-PT}) — AT / SAF-T PT compliant starter series.
     * All fiscal & working-document series start in {@link RegistrationStatus#PENDING_REGISTRATION}
     * until an ATCUD validation code is obtained via AT {@code SeriesWS} or Portal das Finanças.
     */
    public static DocumentSeriesPresetProvider portugalPreset() {
        return new DocumentSeriesPresetProvider() {
            @Override
            public String localeCode() {
                return "pt-PT";
            }

            @Override
            public List<CreateDocumentSeriesCommand> buildPresets(BootstrapLocaleSeriesCommand cmd) {
                String yearCode = cmd.fiscalYear() + "A";
                return List.of(
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_INVOICE, yearCode,
                                "Fatura " + cmd.fiscalYear(), "FT {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_SIMPLIFIED, yearCode,
                                "Fatura Simplificada " + cmd.fiscalYear(), "FS {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_INVOICE_RECEIPT, yearCode,
                                "Fatura-Recibo " + cmd.fiscalYear(), "FR {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_CREDIT_NOTE, yearCode,
                                "Nota de Crédito " + cmd.fiscalYear(), "NC {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_DEBIT_NOTE, yearCode,
                                "Nota de Débito " + cmd.fiscalYear(), "ND {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_TICKET_PREVIEW, yearCode,
                                "Consulta de Mesa " + cmd.fiscalYear(), "CM {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.SALE_DELIVERY_NOTE, yearCode,
                                "Guia de Remessa " + cmd.fiscalYear(), "GR {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.INVENTORY_TRANSFER, yearCode,
                                "Guia de Transporte " + cmd.fiscalYear(), "GT {CODE}/"),
                        fiscalSeries(cmd, "pt-PT", DocumentType.TREASURY_RECEIPT, yearCode,
                                "Recibo " + cmd.fiscalYear(), "RC {CODE}/")
                );
            }
        };
    }

    /**
     * Cabo Verde ({@code pt-CV}) — DNRE / e-Fatura (IUD / LED) compliant starter series.
     * Series start in {@link RegistrationStatus#PENDING_REGISTRATION} until registered with DNRE.
     */
    public static DocumentSeriesPresetProvider caboVerdePreset() {
        return new DocumentSeriesPresetProvider() {
            @Override
            public String localeCode() {
                return "pt-CV";
            }

            @Override
            public List<CreateDocumentSeriesCommand> buildPresets(BootstrapLocaleSeriesCommand cmd) {
                String yearCode = cmd.fiscalYear() + "A";
                return List.of(
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_INVOICE, yearCode,
                                "Fatura " + cmd.fiscalYear(), "FT {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_SIMPLIFIED, yearCode,
                                "Fatura Simplificada " + cmd.fiscalYear(), "FS {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_INVOICE_RECEIPT, yearCode,
                                "Fatura-Recibo " + cmd.fiscalYear(), "FR {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_CREDIT_NOTE, yearCode,
                                "Nota de Crédito " + cmd.fiscalYear(), "NC {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_DEBIT_NOTE, yearCode,
                                "Nota de Débito " + cmd.fiscalYear(), "ND {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_TICKET_PREVIEW, yearCode,
                                "Consulta de Mesa " + cmd.fiscalYear(), "CM {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.SALE_DELIVERY_NOTE, yearCode,
                                "Guia de Remessa " + cmd.fiscalYear(), "GR {CODE}/"),
                        fiscalSeries(cmd, "pt-CV", DocumentType.TREASURY_RECEIPT, yearCode,
                                "Recibo " + cmd.fiscalYear(), "RC {CODE}/")
                );
            }
        };
    }

    /**
     * Generic international ({@code default}) starter series ready to allocate immediately
     * ({@link RegistrationStatus#NOT_REQUIRED}).
     */
    public static DocumentSeriesPresetProvider defaultPreset() {
        return new DocumentSeriesPresetProvider() {
            @Override
            public String localeCode() {
                return DocumentSeriesInfo.DEFAULT_LOCALE;
            }

            @Override
            public List<CreateDocumentSeriesCommand> buildPresets(BootstrapLocaleSeriesCommand cmd) {
                String yearCode = String.valueOf(cmd.fiscalYear());
                return List.of(
                        standardSeries(cmd, DocumentType.SALE_INVOICE, yearCode,
                                "Invoice " + cmd.fiscalYear(), "{DOC_CODE}/{YEAR}/"),
                        standardSeries(cmd, DocumentType.SALE_SIMPLIFIED, yearCode,
                                "Sales Receipt " + cmd.fiscalYear(), "{DOC_CODE}/{YEAR}/"),
                        standardSeries(cmd, DocumentType.SALE_CREDIT_NOTE, yearCode,
                                "Credit Note " + cmd.fiscalYear(), "{DOC_CODE}/{YEAR}/"),
                        standardSeries(cmd, DocumentType.SALE_TICKET_PREVIEW, yearCode,
                                "Ticket Preview " + cmd.fiscalYear(), "{DOC_CODE}/{YEAR}/"),
                        standardSeries(cmd, DocumentType.TREASURY_Z_CLOSURE, yearCode,
                                "Z-Closure " + cmd.fiscalYear(), "{DOC_CODE}/{YEAR}/")
                );
            }
        };
    }

    private static CreateDocumentSeriesCommand fiscalSeries(
            BootstrapLocaleSeriesCommand cmd,
            String localeCode,
            DocumentType docType,
            String seriesCode,
            String name,
            String prefixTemplate
    ) {
        return new CreateDocumentSeriesCommand(
                null,
                cmd.companyId(),
                cmd.storeId(),
                cmd.terminalId(),
                localeCode,
                docType.code(),
                seriesCode,
                name,
                prefixTemplate,
                null,
                "/",
                6,
                1L,
                null,
                1,
                ResetPolicy.NEVER,
                null,
                RegistrationStatus.PENDING_REGISTRATION,
                true,
                true,
                null,
                null,
                true
        );
    }

    private static CreateDocumentSeriesCommand standardSeries(
            BootstrapLocaleSeriesCommand cmd,
            DocumentType docType,
            String seriesCode,
            String name,
            String prefixTemplate
    ) {
        return new CreateDocumentSeriesCommand(
                null,
                cmd.companyId(),
                cmd.storeId(),
                cmd.terminalId(),
                DocumentSeriesInfo.DEFAULT_LOCALE,
                docType.code(),
                seriesCode,
                name,
                prefixTemplate,
                null,
                "/",
                6,
                1L,
                null,
                1,
                ResetPolicy.YEARLY,
                null,
                RegistrationStatus.NOT_REQUIRED,
                true,
                false,
                null,
                null,
                true
        );
    }
}
