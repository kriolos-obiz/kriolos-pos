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
 * Service Provider Interface (SPI) supplying locale-specific starter sets of
 * {@link CreateDocumentSeriesCommand} definitions (e.g. {@code pt-PT}, {@code pt-CV}, {@code default}).
 */
public interface DocumentSeriesPresetProvider {

    /**
     * BCP 47 locale identifier handled by this provider (e.g. {@code "pt-PT"}, {@code "pt-CV"}, {@code "default"}).
     */
    String localeCode();

    /**
     * Generates the starter series definitions for the requested scope and fiscal year.
     */
    List<CreateDocumentSeriesCommand> buildPresets(BootstrapLocaleSeriesCommand command);
}
