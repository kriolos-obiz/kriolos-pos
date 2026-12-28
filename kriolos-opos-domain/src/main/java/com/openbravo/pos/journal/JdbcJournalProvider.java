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
package com.openbravo.pos.journal;

import com.openbravo.data.loader.Session;
import com.openbravo.pos.spi.journal.JournalContext;
import com.openbravo.pos.spi.journal.JournalProvider;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.NoOpJournalService;

/**
 * {@link java.util.ServiceLoader}-discovered JDBC {@link JournalProvider} creating a
 * {@link DataLogicJournal} when {@link JournalContext#enabled()} is {@code true} and a
 * {@link Session} is present in {@link JournalContext#ATTR_SESSION}.
 */
public class JdbcJournalProvider implements JournalProvider {

    public static final String PROVIDER_ID = "jdbc";

    public JdbcJournalProvider() {
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public JournalService create(JournalContext context) {
        if (context == null || !context.enabled()) {
            return NoOpJournalService.INSTANCE;
        }
        return context.attribute(JournalContext.ATTR_SESSION, Session.class)
                .<JournalService>map(DataLogicJournal::new)
                .orElse(NoOpJournalService.INSTANCE);
    }
}
