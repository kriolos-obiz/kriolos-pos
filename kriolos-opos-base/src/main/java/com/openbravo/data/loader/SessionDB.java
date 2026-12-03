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

/**
 *
 * @author adrianromero
 */
public interface SessionDB {

    /**
     *
     * @return
     */
    String TRUE();

    /**
     *
     * @return
     */
    String FALSE();

    /**
     *
     * @return
     */
    String INTEGER_NULL();

    /**
     *
     * @return
     */
    String CHAR_NULL();

    /**
     *
     * @return
     */
    String getName();

    /**
     *
     * @param s
     * @param sequence
     * @return
     */
    SentenceFind<?> getSequenceSentence(Session s, String sequence);

    /**
     *
     * @param s
     * @param sequence
     * @return
     */
    SentenceExec resetSequenceSentence(Session s, String sequence);
    
}


