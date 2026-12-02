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

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Journal SPI & Disableable Registry Tests (KP-228)")
class JournalSpiTest {

    @Test
    @DisplayName("Returns NoOpJournalService when no provider is present or when disabled in JournalContext")
    void returnsNoOpWhenDisabledOrUnprovided() {
        // 1. No providers installed
        JournalService noProviders = JournalServiceRegistry.resolve(
                new JournalContext(true, null, Map.of()), List.of());
        assertSame(NoOpJournalService.INSTANCE, noProviders);
        assertFalse(noProviders.isEnabled());
        assertTrue(noProviders.queryEvents(JournalQuery.recent(10)).isEmpty());
        assertTrue(noProviders.verifyChain().valid());

        // 2. Provider present, but context explicitly disables journaling
        JournalProvider stubProvider = stubProvider("jdbc", 10);
        JournalService disabled = JournalServiceRegistry.resolve(
                JournalContext.disabled(), List.of(stubProvider));
        assertSame(NoOpJournalService.INSTANCE, disabled);
        assertFalse(disabled.isEnabled());
    }

    @Test
    @DisplayName("Selects lowest-priority enabled provider or honors preferredProviderId")
    void selectsByPriorityOrPreferredProviderId() {
        JournalProvider secondary = stubProvider("jsonl", 50);
        JournalProvider primary = stubProvider("jdbc", 10);

        JournalService auto = JournalServiceRegistry.resolve(
                new JournalContext(true, null, Map.of()), List.of(secondary, primary));
        assertTrue(auto.isEnabled());
        assertEquals("jdbc", auto.verifyChain().message());

        JournalService preferred = JournalServiceRegistry.resolve(
                new JournalContext(true, "jsonl", Map.of()), List.of(secondary, primary));
        assertTrue(preferred.isEnabled());
        assertEquals("jsonl", preferred.verifyChain().message());
    }

    private static JournalProvider stubProvider(String id, int priority) {
        return new JournalProvider() {
            @Override
            public String providerId() {
                return id;
            }

            @Override
            public int priority() {
                return priority;
            }

            @Override
            public JournalService create(JournalContext context) {
                return new JournalService() {
                    @Override
                    public boolean isEnabled() {
                        return true;
                    }

                    @Override
                    public JournalEntry record(RecordJournalEventCommand command) {
                        return NoOpJournalService.INSTANCE.record(command);
                    }

                    @Override
                    public List<JournalEntry> queryEvents(JournalQuery query) {
                        return List.of();
                    }

                    @Override
                    public JournalChainVerificationResult verifyChain() {
                        return new JournalChainVerificationResult(true, 0, null, id);
                    }
                };
            }
        };
    }
}
