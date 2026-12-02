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

import com.openbravo.basic.AppLocal;
import java.sql.*;
import java.util.*; 
import com.openbravo.basic.BasicException;

/**
 *
 * @author JG uniCenta
 */
public class MetaSentence extends JDBCBaseSentence<Object> {
    
    private String m_sSentence;
    protected SerializerRead<?> m_SerRead = null;
    protected SerializerWrite<?> m_SerWrite = null;

    public MetaSentence(Session s, String sSentence, SerializerWrite<?> serwrite, SerializerRead<?> serread) {
        super(s);
        m_sSentence = sSentence;
        m_SerWrite = serwrite;
        m_SerRead = serread;
    }

    public MetaSentence(Session s, String sSentence, SerializerRead<?> serread) {
        this(s, sSentence, null, serread);
    }
    
    private static class MetaParameter implements DataWrite {

        private final ArrayList<Object> m_aParams = new ArrayList<>();;

        public MetaParameter() {}
        
        public void setDouble(int paramIndex, Double dValue) throws BasicException {
            throw new BasicException(AppLocal.getIntString("exception.noparamtype"));
        }
        public void setBoolean(int paramIndex, Boolean bValue) throws BasicException {
            throw new BasicException(AppLocal.getIntString("exception.noparamtype"));
        }
        public void setInt(int paramIndex, Integer iValue) throws BasicException {
            throw new BasicException(AppLocal.getIntString("exception.noparamtype"));
        }   
        public void setString(int paramIndex, String sValue) throws BasicException {
            ensurePlace(paramIndex - 1);
            m_aParams.set(paramIndex - 1, sValue);
        }
        public void setTimestamp(int paramIndex, java.util.Date dValue) throws BasicException {
            throw new BasicException(AppLocal.getIntString("exception.noparamtype"));
        }
//        public void setBinaryStream(int paramIndex, java.io.InputStream in, int length) throws DataException {
//             throw new DataException("Param type not allowed");
//       }
        public void setBytes(int paramIndex, byte[] value) throws BasicException {
             throw new BasicException(AppLocal.getIntString("exception.noparamtype"));
       }
        public void setObject(int paramIndex, Object value) throws BasicException {
            setString(paramIndex, (value == null) ? null : value.toString());
        }

        public String getString(int index) {
            return (String) m_aParams.get(index);
        }    
        
        private void ensurePlace(int i) {
            m_aParams.ensureCapacity(i);
            while (i >= m_aParams.size()){
                m_aParams.add(null);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private DataResultSet<Object> wrapResultSet(ResultSet rs) {
        return new JDBCDataResultSet<>(rs, (SerializerRead<Object>) m_SerRead);
    }

    /**
     *
     * @param params
     * @return
     * @throws BasicException
     */
    @Override
    @SuppressWarnings("unchecked")
    public DataResultSet<Object> openExec(Object params) throws BasicException {
        
        closeExec();
        
        try {
            DatabaseMetaData db = session.getConnection().getMetaData();

            MetaParameter mp = new MetaParameter();               
            if (params != null) {
                // si m_SerWrite fuera null deberiamos cascar
                ((SerializerWrite<Object>) m_SerWrite).writeValues(mp, params);  
            }

            // Catalogs Has Schemas Has Objects

            // Lo generico de la base de datos
            if ("getCatalogs".equals(m_sSentence)) {
                return wrapResultSet(db.getCatalogs());
            } else if ("getSchemas".equals(m_sSentence)) {
                return wrapResultSet(db.getSchemas());
            } else if ("getTableTypes".equals(m_sSentence)) {
                return wrapResultSet(db.getTableTypes());
            } else if ("getTypeInfo".equals(m_sSentence)) {
                return wrapResultSet(db.getTypeInfo());

            // Los objetos por catalogo, esquema

            // Los tipos definidos por usuario
            } else if ("getUDTs".equals(m_sSentence)) {
                return wrapResultSet(db.getUDTs(mp.getString(0), mp.getString(1), null, null));      
            } else if ("getSuperTypes".equals(m_sSentence)) {
                return wrapResultSet(db.getSuperTypes(mp.getString(0), mp.getString(1), mp.getString(2)));      

            // Los atributos
            } else if ("getAttributes".equals(m_sSentence)) {
                return wrapResultSet(db.getAttributes(mp.getString(0), mp.getString(1), null, null));

            // Las Tablas y sus objetos relacionados
            } else if ("getTables".equals(m_sSentence)) {
                return wrapResultSet(db.getTables(mp.getString(0), mp.getString(1), null, null));
            } else if ("getSuperTables".equals(m_sSentence)) {
                return wrapResultSet(db.getSuperTables(mp.getString(0), mp.getString(1), mp.getString(2)));       
            } else if ("getTablePrivileges".equals(m_sSentence)) {
                return wrapResultSet(db.getTablePrivileges(mp.getString(0), mp.getString(1), mp.getString(2)));
            } else if ("getBestRowIdentifier".equals(m_sSentence)) {
                return wrapResultSet(db.getBestRowIdentifier(mp.getString(0), mp.getString(1), mp.getString(2), 0, true));
            } else if ("getPrimaryKeys".equals(m_sSentence)) {
                return wrapResultSet(db.getPrimaryKeys(mp.getString(0), mp.getString(1), mp.getString(2)));
            } else if ("getColumnPrivileges".equals(m_sSentence)) {            
                return wrapResultSet(db.getColumnPrivileges(mp.getString(0), mp.getString(1), mp.getString(2), null));
            } else if ("getColumns".equals(m_sSentence)) {
                return wrapResultSet(db.getColumns(mp.getString(0), mp.getString(1), mp.getString(2), null));
            } else if ("getVersionColumns".equals(m_sSentence)) {
                return wrapResultSet(db.getVersionColumns(mp.getString(0), mp.getString(1), mp.getString(2)));
            } else if ("getIndexInfo".equals(m_sSentence)) {
                return wrapResultSet(db.getIndexInfo(mp.getString(0), mp.getString(1), mp.getString(2), false, false));
            } else if ("getExportedKeys".equals(m_sSentence)) {
                return wrapResultSet(db.getExportedKeys(mp.getString(0), mp.getString(1), mp.getString(2)));
            } else if ("getImportedKeys".equals(m_sSentence)) {
                return wrapResultSet(db.getImportedKeys(mp.getString(0), mp.getString(1), mp.getString(2)));
            } else if ("getCrossReference".equals(m_sSentence)) {
                return wrapResultSet(db.getCrossReference(mp.getString(0), mp.getString(1), mp.getString(2), null, null, null));

            // Los procedimientos y sus objetos relacionados
            } else if ("getProcedures".equals(m_sSentence)) {
                return wrapResultSet(db.getProcedures(mp.getString(0), mp.getString(1), null));
            } else if ("getProcedureColumns".equals(m_sSentence)) {
                return wrapResultSet(db.getProcedureColumns(mp.getString(0), mp.getString(1), mp.getString(2), null));

            } else {
                return null;
            }
        } catch (SQLException eSQL) {
            throw new BasicException(eSQL);
        }
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void closeExec() throws BasicException {}
    
    /**
     *
     * @return
     * @throws BasicException
     */
    @Override
    public DataResultSet<Object> moreResults() throws BasicException {
        return null;
    }
}
