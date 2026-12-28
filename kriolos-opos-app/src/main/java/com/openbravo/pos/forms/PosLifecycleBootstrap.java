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
package com.openbravo.pos.forms;

import com.openbravo.pos.docseries.DocumentSeriesService;
import com.openbravo.pos.docseries.DocumentSeriesTicketInterceptor;
import com.openbravo.pos.journal.AuditJournalTicketInterceptor;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.sales.DataLogicSales;
import com.openbravo.pos.sales.TicketLifecycleInterceptor;
import com.openbravo.pos.spi.journal.JournalContext;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.JournalServiceRegistry;
import com.openbravo.pos.spi.journal.NoOpJournalService;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Application composition root wiring optional, decoupled {@link TicketLifecycleInterceptor}s
 * (Document Number Series and Audit Journal) into {@link DataLogicSales} based on configuration
 * flags ({@code docseries.enabled}, {@code journal.enabled}) and SPI discovery.
 */
public final class PosLifecycleBootstrap {

    public static final String PROP_DOCSERIES_ENABLED = "docseries.enabled";
    public static final String PROP_JOURNAL_ENABLED = "journal.enabled";

    private static final Logger LOGGER = Logger.getLogger(PosLifecycleBootstrap.class.getName());

    private PosLifecycleBootstrap() {
    }

    /**
     * Idempotently wires configured {@link TicketLifecycleInterceptor}s onto the session's
     * {@link DataLogicSales} singleton and returns the resolved {@link JournalService}
     * (or {@link NoOpJournalService#INSTANCE} when journaling is disabled or unprovided).
     */
    public static JournalService wire(AppView app) {
        Objects.requireNonNull(app, "app must not be null");
        if (app.getSession() == null) {
            return NoOpJournalService.INSTANCE;
        }

        DataLogicSales dlSales = app.getBean(DataLogicSales.class);
        if (dlSales == null) {
            return NoOpJournalService.INSTANCE;
        }

        List<TicketLifecycleInterceptor> interceptors = new ArrayList<>();

        boolean docSeriesEnabled = isFlagEnabled(app, PROP_DOCSERIES_ENABLED, true);
        if (docSeriesEnabled) {
            DocumentSeriesService seriesService = app.getBean(DocumentSeriesService.class);
            if (seriesService != null) {
                interceptors.add(new DocumentSeriesTicketInterceptor(seriesService));
            }
        }

        boolean journalEnabled = isFlagEnabled(app, PROP_JOURNAL_ENABLED, true);
        JournalContext journalContext = journalEnabled
                ? JournalContext.enabledWith(JournalContext.ATTR_SESSION, app.getSession())
                : JournalContext.disabled();
        JournalService journalService = JournalServiceRegistry.resolve(journalContext);
        if (journalService.isEnabled()) {
            interceptors.add(new AuditJournalTicketInterceptor(journalService));
        }

        dlSales.setTicketLifecycleInterceptors(interceptors);
        LOGGER.log(Level.INFO,
                "Wired {0} TicketLifecycleInterceptor(s) [docSeries={1}, journalEnabled={2}]",
                new Object[]{interceptors.size(), docSeriesEnabled, journalService.isEnabled()});
        return journalService;
    }

    private static boolean isFlagEnabled(AppView app, String key, boolean defaultValue) {
        if (app.getProperties() == null) {
            return defaultValue;
        }
        String value = app.getProperties().getProperty(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return !"false".equalsIgnoreCase(value.trim());
    }
}
