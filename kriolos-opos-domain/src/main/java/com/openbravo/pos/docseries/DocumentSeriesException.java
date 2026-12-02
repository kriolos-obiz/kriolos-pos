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

import com.openbravo.basic.BasicException;

/**
 * Domain exception hierarchy for Document Number Series operations.
 * Extends {@link BasicException} so failures automatically trigger rollback inside
 * KriolOS {@link com.openbravo.data.loader.Transaction} blocks.
 */
public class DocumentSeriesException extends BasicException {

    private static final long serialVersionUID = 1L;

    public enum ErrorCode {
        NOT_FOUND,
        INACTIVE,
        NOT_REGISTERED,
        OUTSIDE_VALIDITY_WINDOW,
        EXHAUSTED,
        IMMUTABLE_USED_SERIES,
        REGISTRATION_FAILED
    }

    private final ErrorCode errorCode;

    public DocumentSeriesException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public DocumentSeriesException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
