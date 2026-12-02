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
 * @author JG uniCenta
 */
public class SequenceForDerby extends BaseSentence<Integer> {

    private BaseSentence<Void> sent1;
    private BaseSentence<Void> sent2;
    private BaseSentence<Integer> sent3;

    public SequenceForDerby(Session s, String sSeqTable) {

        sent1 = new StaticSentence<>(s, "DELETE FROM  " + sSeqTable);
        sent2 = new StaticSentence<>(s, "INSERT INTO " + sSeqTable + " VALUES (DEFAULT)");
        sent3 = new StaticSentence<>(s, "SELECT IDENTITY_VAL_LOCAL() FROM " + sSeqTable, null, SerializerReadInteger.INSTANCE);
    }

    @Override
    public DataResultSet<Integer> openExec(Object params) throws BasicException {
        sent1.exec();
        sent2.exec();
        return sent3.openExec(null);
    }

    @Override
    public DataResultSet<Integer> moreResults() throws BasicException {
        return sent3.moreResults();
    }

    @Override
    public void closeExec() throws BasicException {
        sent3.closeExec();
    }
}
