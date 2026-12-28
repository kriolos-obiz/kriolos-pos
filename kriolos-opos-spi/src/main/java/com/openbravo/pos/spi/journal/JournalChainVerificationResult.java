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

/**
 * Result of verifying the SHA-256 tamper-evident hash chain across {@code pos_journal}.
 */
public record JournalChainVerificationResult(
        boolean valid,
        long entriesChecked,
        String firstBrokenEventId,
        String message
) {
    public static JournalChainVerificationResult ok(long entriesChecked) {
        return new JournalChainVerificationResult(true, entriesChecked, null, "Chain intact");
    }

    public static JournalChainVerificationResult broken(long entriesChecked, String eventId, String reason) {
        return new JournalChainVerificationResult(false, entriesChecked, eventId, reason);
    }
}
