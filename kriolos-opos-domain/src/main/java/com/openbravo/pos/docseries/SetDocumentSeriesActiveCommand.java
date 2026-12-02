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

/**
 * Single-purpose command to toggle {@code doc_series.active} ({@code true} / {@code false})
 * without supplying a full series update payload.
 */
public record SetDocumentSeriesActiveCommand(
        String seriesId,
        boolean active,
        String reason
) {
    public SetDocumentSeriesActiveCommand {
        if (seriesId == null || seriesId.isBlank()) {
            throw new IllegalArgumentException("seriesId must not be blank");
        }
        seriesId = seriesId.trim();
    }

    public static SetDocumentSeriesActiveCommand deactivate(String seriesId) {
        return new SetDocumentSeriesActiveCommand(seriesId, false, null);
    }

    public static SetDocumentSeriesActiveCommand activate(String seriesId) {
        return new SetDocumentSeriesActiveCommand(seriesId, true, null);
    }
}
