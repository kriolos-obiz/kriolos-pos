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

import com.openbravo.data.loader.Session;
import com.openbravo.pos.container.BeanContainer;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import com.openbravo.pos.docseries.DocumentSeriesService;
import com.openbravo.pos.docseries.DocumentSeriesTicketInterceptor;
import com.openbravo.pos.journal.AuditJournalTicketInterceptor;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.sales.DataLogicSales;
import com.openbravo.pos.spi.config.AppProperties;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.NoOpJournalService;
import java.lang.reflect.Proxy;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PosLifecycleBootstrap Composition Root Tests (KP-231)")
class PosLifecycleBootstrapTest extends AbstractLiquibaseDatabaseTest {

    @BeforeEach
    void clearBefore() {
        BeanContainer.cleanAll();
    }

    @AfterEach
    void clearAfter() {
        BeanContainer.cleanAll();
    }

    @Test
    @DisplayName("Wires DocumentSeries + AuditJournal interceptors in order, stays idempotent, and resolves singleton DocumentSeriesService")
    void wiresInterceptorsIdempotentlyWhenEnabled() {
        Properties props = new Properties();
        AppView app = createTestAppView(session(), props);

        JournalService journal = PosLifecycleBootstrap.wire(app);
        assertTrue(journal.isEnabled());

        DataLogicSales dlSales = app.getBean(DataLogicSales.class);
        assertNotNull(dlSales);
        assertEquals(2, dlSales.getTicketLifecycleInterceptors().size());
        assertTrue(dlSales.getTicketLifecycleInterceptors().get(0) instanceof DocumentSeriesTicketInterceptor);
        assertTrue(dlSales.getTicketLifecycleInterceptors().get(1) instanceof AuditJournalTicketInterceptor);

        // Idempotent second call must not duplicate interceptors
        PosLifecycleBootstrap.wire(app);
        assertEquals(2, dlSales.getTicketLifecycleInterceptors().size());

        // Singleton DocumentSeriesService via BeanContainer
        DocumentSeriesService s1 = app.getBean(DocumentSeriesService.class);
        DocumentSeriesService s2 = app.getBean(DocumentSeriesService.class);
        assertNotNull(s1);
        assertSame(s1, s2);
    }

    @Test
    @DisplayName("Respects docseries.enabled=false and journal.enabled=false with zero interceptors and NoOpJournalService")
    void disablesInterceptorsWhenConfiguredFalse() {
        Properties props = new Properties();
        props.setProperty(PosLifecycleBootstrap.PROP_DOCSERIES_ENABLED, "false");
        props.setProperty(PosLifecycleBootstrap.PROP_JOURNAL_ENABLED, "false");
        AppView app = createTestAppView(session(), props);

        JournalService journal = PosLifecycleBootstrap.wire(app);
        assertSame(NoOpJournalService.INSTANCE, journal);
        assertFalse(journal.isEnabled());

        DataLogicSales dlSales = app.getBean(DataLogicSales.class);
        assertTrue(dlSales.getTicketLifecycleInterceptors().isEmpty());
    }

    private static AppView createTestAppView(Session session, Properties props) {
        AppProperties appProps = (AppProperties) Proxy.newProxyInstance(
                AppProperties.class.getClassLoader(),
                new Class<?>[]{AppProperties.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getProperty" -> props.getProperty((String) args[0]);
                    case "getHost" -> "POS-TEST";
                    default -> null;
                });

        return (AppView) Proxy.newProxyInstance(
                AppView.class.getClassLoader(),
                new Class<?>[]{AppView.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getProperties" -> appProps;
                    case "getBean" -> {
                        if (args.length == 1 && args[0] instanceof Class<?> clazz) {
                            yield BeanContainer.getBean(clazz, (AppView) proxy);
                        }
                        if (args.length == 1 && args[0] instanceof String name) {
                            yield BeanContainer.getBean(name, (AppView) proxy);
                        }
                        throw new BeanFactoryException("Unsupported getBean signature");
                    }
                    default -> null;
                });
    }
}
