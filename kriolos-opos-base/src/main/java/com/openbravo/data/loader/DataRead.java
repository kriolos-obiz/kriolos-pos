//    KriolOS POS
//    Copyright (c) 2019-2023 KriolOS
//
//    This program is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    This program is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with this program.  If not, see <http://www.gnu.org/licenses/>.
package com.openbravo.data.loader;

import com.openbravo.basic.BasicException;

/**
 *
 * @author adrian
 */
public interface DataRead {

    Integer getInt(int columnIndex) throws BasicException;

    String getString(int columnIndex) throws BasicException;

    Double getDouble(int columnIndex) throws BasicException;

    Boolean getBoolean(int columnIndex) throws BasicException;

    java.util.Date getTimestamp(int columnIndex) throws BasicException;
    
    java.util.Date getDate(int columnIndex) throws BasicException;
    
    byte[] getBytes(int columnIndex) throws BasicException;

    Object getObject(int columnIndex) throws BasicException;

    DataField[] getDataField() throws BasicException;
}
