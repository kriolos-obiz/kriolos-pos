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
package com.openbravo.pos.sales;

import com.openbravo.pos.ticket.TicketTaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.sales.TaxService;
import com.openbravo.pos.sales.DataLogicTax;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.ticket.FindTicketsInfo;
import com.openbravo.pos.pim.UomInfo;
import com.openbravo.pos.inventory.LocationInfo;
import com.openbravo.pos.inventory.ProductsBundleInfo;
import com.openbravo.pos.inventory.RecordStockMovementCommand;
import com.openbravo.pos.inventory.TaxCustCategoryInfo;
import com.openbravo.pos.inventory.TaxCategoryInfo;
import com.openbravo.pos.inventory.AttributeSetInfo;
import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import com.openbravo.data.model.Field;
import com.openbravo.data.model.Row;
import com.openbravo.format.Formats;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.customers.CustomerTransaction;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.docseries.AllocateDocumentNumberCommand;
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.DocumentSeriesService;
import com.openbravo.pos.docseries.DocumentType;
import com.openbravo.pos.docseries.IssuedDocumentNumber;
import com.openbravo.pos.docseries.TicketReference;
import com.openbravo.pos.ticket.immutable.TicketCustomerSnapshot;
import com.openbravo.pos.ticket.immutable.TicketLineSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshotFactory;
import com.openbravo.pos.ticket.immutable.TicketTaxSnapshot;
import com.openbravo.pos.ticket.security.TicketSecurityContext;
import com.openbravo.pos.ticket.security.TicketSecurityRecord;
import com.openbravo.pos.ticket.security.TicketSecurityRegistry;
import com.openbravo.pos.ticket.security.WormSha256SecurityProvider;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.container.BeanFactoryDataSingle;
import com.openbravo.pos.inventory.*;
import com.openbravo.pos.sales.restaurant.FloorsInfo;
import com.openbravo.pos.sales.restaurant.DataLogicRestaurant;
import com.openbravo.pos.sales.restaurant.RestaurantService;
import com.openbravo.pos.sales.DataLogicAudit;
import com.openbravo.pos.payment.DataLogicPayments;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.payment.PaymentInfoTicket;
import com.openbravo.pos.payment.TreasuryService;
import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.pos.catalog.CatalogServiceImpl;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.container.BeanFactoryDataSingle;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.sales.ReprintTicketInfo;
import com.openbravo.pos.sales.TicketLifecycleService;
import com.openbravo.pos.voucher.DataLogicVouchers;
import com.openbravo.pos.voucher.VoucherService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author adrianromero
 * @author jackgerrard
 */
public class DataLogicSales extends BeanFactoryDataSingle implements TicketLifecycleService {

    protected Session sessionDB;

    protected Datas[] auxiliarDatas;
    protected Datas[] stockdiaryDatas;
    protected Datas[] paymenttabledatas;
    protected Datas[] stockdatas;
    protected Datas[] stockAdjustDatas;
    protected Row customersRow;

    private static final String PAYMENT_METHOD_DEBT = "debt";
    private static final String PAYMENT_METHOD_DEBTPAID = "debtpaid";
    private static final String PREPAY = "prepay";
    private static final Logger LOGGER = Logger.getLogger("com.openbravo.pos.forms.DataLogicSales");
    private TicketSecurityRegistry ticketSecurityRegistry = TicketSecurityRegistry.defaultRegistry();
    private DocumentSeriesService documentSeriesService;

    public TicketSecurityRegistry getTicketSecurityRegistry() {
        return ticketSecurityRegistry;
    }

    public void setTicketSecurityRegistry(TicketSecurityRegistry ticketSecurityRegistry) {
        this.ticketSecurityRegistry = Objects.requireNonNull(
                ticketSecurityRegistry, "ticketSecurityRegistry must not be null");
    }

    public DocumentSeriesService getDocumentSeriesService() {
        if (documentSeriesService == null && sessionDB != null) {
            documentSeriesService = new DataLogicDocumentSeries(sessionDB);
        }
        return documentSeriesService;
    }

    public void setDocumentSeriesService(DocumentSeriesService documentSeriesService) {
        this.documentSeriesService = documentSeriesService;
    }

    /**
     * @deprecated Use {@link DataLogicInventory#SQL_BUNDLE_LIST} instead.
     */
    @Deprecated
    public static final String SQL_BUNDLE_LIST = DataLogicInventory.SQL_BUNDLE_LIST;

    /**
     * @deprecated Use {@link DataLogicInventory#SQL_AUXILIAR_LIST} instead.
     */
    @Deprecated
    public static final String SQL_AUXILIAR_LIST = DataLogicInventory.SQL_AUXILIAR_LIST;

    public DataLogicSales() {
        stockdiaryDatas = new Datas[]{
            Datas.STRING, Datas.TIMESTAMP, Datas.INT, Datas.STRING,
            Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.DOUBLE,
            Datas.STRING, Datas.STRING, Datas.STRING};

        paymenttabledatas = null;

        stockdatas = new Datas[]{
            Datas.STRING, Datas.STRING, Datas.STRING,
            Datas.DOUBLE, Datas.DOUBLE, Datas.DOUBLE};

        stockAdjustDatas = new Datas[]{
            Datas.STRING,
            Datas.STRING,
            Datas.STRING,
            Datas.DOUBLE};

        auxiliarDatas = new Datas[]{
            Datas.STRING, Datas.STRING, Datas.STRING,
            Datas.STRING, Datas.STRING, Datas.STRING};

        customersRow = null;
    }

    /**
     *
     * @param s session
     */
    @Override
    public void init(Session s) {
        this.sessionDB = s;
    }

    /**
     * @deprecated Use {@link DataLogicCustomers#getCustomersRow()} instead.
     */
    @Deprecated
    public final Row getCustomersRow() {
        return getCustomerDataLogic().getCustomersRow();
    }

    public DataLogicInventory getDataLogicInventory() {
        if (app != null) {
            try {
                return app.getBean(DataLogicInventory.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicInventory fallback = new DataLogicInventory();
        fallback.init(sessionDB);
        return fallback;
    }

    public StockService getStockService() {
        if (app != null) {
            try {
                return app.getBean(StockService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        return getDataLogicInventory();
    }

    public InventoryService getInventoryService() {
        if (app != null) {
            try {
                return app.getBean(InventoryService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        return getDataLogicInventory();
    }

    public TaxService getTaxService() {
        if (app != null) {
            try {
                return app.getBean(TaxService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        return getDataLogicTax();
    }

    @Deprecated
    public DataLogicTax getDataLogicTax() {
        if (app != null) {
            try {
                return app.getBean(DataLogicTax.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicTax fallback = new DataLogicTax();
        fallback.init(sessionDB);
        return fallback;
    }

    public RestaurantService getRestaurantService() {
        if (app != null) {
            try {
                return app.getBean(RestaurantService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        return getDataLogicRestaurant();
    }

    /**
     * @deprecated Use {@link #getRestaurantService()} instead.
     */
    @Deprecated
    public DataLogicRestaurant getDataLogicRestaurant() {
        if (app != null) {
            try {
                RestaurantService svc = app.getBean(RestaurantService.class);
                if (svc instanceof DataLogicRestaurant) {
                    return (DataLogicRestaurant) svc;
                }
            } catch (BeanFactoryException ignored) {
            }
            try {
                return app.getBean(DataLogicRestaurant.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicRestaurant fallback = new DataLogicRestaurant();
        fallback.init(sessionDB);
        return fallback;
    }

    public CatalogService getCatalogService() {
        if (app != null) {
            try {
                return app.getBean(CatalogService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        CatalogServiceImpl fallback = new CatalogServiceImpl();
        fallback.init(sessionDB);
        return fallback;
    }

    public DataLogicPayments getDataLogicPayments() {
        if (app != null) {
            try {
                return app.getBean(DataLogicPayments.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicPayments fallback = new DataLogicPayments();
        fallback.init(sessionDB);
        return fallback;
    }

    public TreasuryService getTreasuryService() {
        if (app != null) {
            try {
                return app.getBean(TreasuryService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        return getDataLogicPayments();
    }

    public VoucherService getVoucherService() {
        if (app != null) {
            try {
                return app.getBean(VoucherService.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        return getDataLogicVouchers();
    }

    public DataLogicVouchers getDataLogicVouchers() {
        if (app != null) {
            try {
                return app.getBean(DataLogicVouchers.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicVouchers fallback = new DataLogicVouchers();
        fallback.init(sessionDB);
        return fallback;
    }

    public DataLogicAudit getDataLogicAudit() {
        if (app != null) {
            try {
                return app.getBean(DataLogicAudit.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicAudit fallback = new DataLogicAudit();
        fallback.init(sessionDB);
        return fallback;
    }

    /**
     * @deprecated Use {@link DataLogicInventory#getProductStockState(String, String)} instead.
     */
    @Deprecated
    public final ProductStock getProductStockState(String pId, String location) throws BasicException {
        return getDataLogicInventory().getProductStockState(pId, location);
    }

    /**
     * @deprecated Use {@link DataLogicInventory#getProductStockList(String)} instead.
     */
    @Deprecated
    public final List<ProductStock> getProductStockList(String pId) throws BasicException {
        return getDataLogicInventory().getProductStockList(pId);
    }

    /**
     * JG Sept 2017
     *
     * @return
     * @throws BasicException
     */
    public final List<ReprintTicketInfo> getReprintTicketList() throws BasicException {
        return (List<ReprintTicketInfo>) new StaticSentence(sessionDB, """
            SELECT 
                T.TICKETID, 
                T.TICKETTYPE, 
                R.DATENEW, 
                P.NAME, 
                C.NAME, 
                SUM(PM.TOTAL), 
                T.STATUS 
            FROM receipts R 
            JOIN tickets T ON R.ID = T.ID 
            LEFT OUTER JOIN payments PM ON R.ID = PM.RECEIPT 
            LEFT OUTER JOIN customers C ON C.ID = T.CUSTOMER 
            LEFT OUTER JOIN people P ON T.PERSON = P.ID 
            GROUP BY 
                T.ID, 
                T.TICKETID, 
                T.TICKETTYPE, 
                R.DATENEW, 
                P.NAME, 
                C.NAME,
                T.STATUS 
            ORDER BY R.DATENEW DESC, T.TICKETID 
            LIMIT 10
            """,
                null,
                new SerializerReadClass(ReprintTicketInfo.class)).list();
    }

    /**
     *
     * @param Id
     * @return
     * @throws BasicException
     */
    public final TicketInfo getReprintTicket(String Id) throws BasicException {

        if (Id == null) {
            return null;
        } else {
            Object[] ticketInfoObjArray = (Object[]) new StaticSentence(sessionDB,
                    "SELECT "
                    + "T.TICKETID, "
                    + "SUM(PM.TOTAL), "
                    + "R.DATENEW, "
                    + "P.NAME, "
                    + "T.TICKETTYPE, "
                    + "C.NAME, "
                    + "T.STATUS "
                    + "FROM receipts "
                    + "R JOIN tickets T ON R.ID = T.ID LEFT OUTER JOIN payments PM "
                    + "ON R.ID = PM.RECEIPT LEFT OUTER JOIN customers C "
                    + "ON C.ID = T.CUSTOMER LEFT OUTER JOIN people P ON T.PERSON = P.ID "
                    + "WHERE T.TICKETID = ?",
                    SerializerWriteString.INSTANCE,
                    new SerializerReadBasic(new Datas[]{Datas.SERIALIZABLE})).find(Id);
            return ticketInfoObjArray == null ? null : (TicketInfo) ticketInfoObjArray[0];
        }
    }

    // Tickets and Receipt list
    public SentenceList<FindTicketsInfo> getTicketsList() {
        return new StaticSentence(sessionDB,
                new QBFBuilder("""
                        SELECT 
                            T.TICKETID, 
                            T.TICKETTYPE, 
                            R.DATENEW, 
                            P.NAME, 
                            C.NAME, 
                            SUM(PM.TOTAL), 
                            T.STATUS 
                        FROM receipts R 
                        JOIN tickets T ON R.ID = T.ID 
                        LEFT OUTER JOIN payments PM ON R.ID = PM.RECEIPT 
                        LEFT OUTER JOIN customers C ON C.ID = T.CUSTOMER 
                        LEFT OUTER JOIN people P ON T.PERSON = P.ID 
                        WHERE ?(QBF_FILTER) 
                        GROUP BY 
                            T.ID, 
                            T.TICKETID, 
                            T.TICKETTYPE, 
                            R.DATENEW, 
                            P.NAME, 
                            C.NAME,
                            T.STATUS
                        ORDER BY R.DATENEW DESC, T.TICKETID
                        """,
                        new String[]{
                            "T.TICKETID", "T.TICKETTYPE", "PM.TOTAL", "R.DATENEW",
                            "R.DATENEW", "P.NAME", "C.NAME"
                        }),
                new SerializerWriteBasic(new Datas[]{
            Datas.OBJECT, Datas.INT,
            Datas.OBJECT, Datas.INT,
            Datas.OBJECT, Datas.DOUBLE,
            Datas.OBJECT, Datas.TIMESTAMP,
            Datas.OBJECT, Datas.TIMESTAMP,
            Datas.OBJECT, Datas.STRING,
            Datas.OBJECT, Datas.STRING
        }),
                new SerializerReadClass(FindTicketsInfo.class));
    }

    /**
     * @deprecated Use {@link TaxService#getTaxCategoryInfoList()} instead.
     */
    @Deprecated
    public final SentenceList<TaxCategoryInfo> getTaxCategoryInfoList() {
        return getTaxService().getTaxCategoryInfoList();
    }

    /**
     * @deprecated Use {@link TaxService#getTaxList()} instead.
     */
    @Deprecated
    public final SentenceList<TaxInfo> getTaxList() {
        return getTaxService().getTaxList();
    }

    /**
     * @deprecated Use {@link TaxService#getTaxListAll()} instead.
     */
    @Deprecated
    public final List<TaxInfo> getTaxListAll() {
        return getTaxService().getTaxListAll();
    }

    /**
     * @deprecated Use {@link TaxService#getTaxCustCategoriesList()} instead.
     */
    @Deprecated
    public final SentenceList<TaxCustCategoryInfo> getTaxCustCategoriesList() {
        return getTaxService().getTaxCustCategoriesList();
    }

    /**
     * JG Apr 2017 - Revised to return Customer Id - cId param
     *
     * @param cId
     * @return
     * @throws BasicException
     * @deprecated Use {@link DataLogicCustomers#getCustomersTransactionList(String)} instead.
     */
    @Deprecated
    public final List<CustomerTransaction> getCustomersTransactionList(String cId) throws BasicException {
        return getDataLogicCustomers().getCustomersTransactionList(cId);
    }

    /**
     * @deprecated Use {@link TaxService#getTaxCategoriesList()} instead.
     */
    @Deprecated
    public final SentenceList<TaxCategoryInfo> getTaxCategoriesList() {
        return getTaxService().getTaxCategoriesList();
    }

    /**
     * @deprecated Use {@link TaxService#getTaxCategoriesListAll()} instead.
     */
    @Deprecated
    public final List<TaxCategoryInfo> getTaxCategoriesListAll() {
        return getTaxService().getTaxCategoriesListAll();
    }

    /**
     * @deprecated Use {@link CatalogService#getAttributeSetListAll()} instead.
     * @return
     */
    @Deprecated
    public final SentenceList<AttributeSetInfo> getAttributeSetList() {
        return new StaticSentence<>(sessionDB, "SELECT ID, NAME FROM attributeset ORDER BY NAME", null,
                (DataRead dr) -> new AttributeSetInfo(dr.getString(1), dr.getString(2)));
    }

    /**
     * @deprecated Use {@link CatalogService#getAttributeSetListAll()} instead.
     * @return
     */
    @Deprecated
    public final List<AttributeSetInfo> getAttributeSetListAll() {
        return getCatalogService().getAttributeSetListAll();
    }

    /**
     * @deprecated Since Nov/2025
     * @return
    /**
     * @deprecated Use {@link InventoryService#getLocationsList()} instead.
     */
    @Deprecated
    public final List<LocationInfo> getLocationsList() throws BasicException {
        return getDataLogicInventory().getLocationsList();
    }

    /**
     * @deprecated Use {@link DataLogicInventory#getLocationsListAll()} instead.
     */
    @Deprecated
    public final List<LocationInfo> getLocationsListAll() {
        return getDataLogicInventory().getLocationsListAll();
    }

    /**
     * @deprecated Use {@link RestaurantService#getFloorsList()} or {@link RestaurantService#getFloorsListAll()} instead.
     */
    @Deprecated
    public final SentenceList<FloorsInfo> getFloorsList() {
        return getRestaurantService().getFloorsList();
    }

    /**
     * @deprecated Use {@link RestaurantService#getFloorTablesList()} or {@link RestaurantService#getFloorTablesListAll()} instead.
     */
    @Deprecated
    public final SentenceList<FloorsInfo> getFloorTablesList() {
        return getRestaurantService().getFloorTablesList();
    }

    /**
     *
     * @param tickettype
     * @param ticketid
     * @return
     * @throws BasicException
     */
    public final TicketInfo loadTicket(final int tickettype, final int ticketid) throws BasicException {

        SerializerWrite<Object[]> sw = new SerializerWriteBasicExt(new Datas[]{Datas.INT, Datas.INT}, new int[]{0, 1});
        Object[] params = new Object[]{tickettype, ticketid};

        TicketInfo ticket = (TicketInfo) new PreparedSentence(sessionDB,
                "SELECT "
                + "T.ID, "
                + "T.TICKETTYPE, "
                + "T.TICKETID, "
                + "COALESCE(T.DATENEW, R.DATENEW), "
                + "COALESCE(T.MONEY, R.MONEY), "
                + "R.ATTRIBUTES, "
                + "T.PERSON, "
                + "COALESCE(T.PERSON_NAME, P.NAME), "
                + "T.CUSTOMER, "
                + "T.STATUS "
                + "FROM tickets T "
                + "LEFT OUTER JOIN receipts R ON R.ID = T.ID "
                + "LEFT OUTER JOIN people P ON T.PERSON = P.ID "
                + "WHERE T.TICKETTYPE = ? AND T.TICKETID = ? "
                + "ORDER BY COALESCE(T.DATENEW, R.DATENEW) DESC",
                sw,
                new SerializerReadClass(TicketInfo.class))
                .find(params);

        setTicketData(ticket);

        return ticket;
    }
    
    /**
     * 
     * @param ticketType
     * @return
     * @throws BasicException 
     */
    public final TicketInfo loadLastTicket(final int ticketType) throws BasicException {

        SerializerWrite<Object[]> serialWriter = new SerializerWriteBasicExt(new Datas[]{Datas.INT}, new int[]{0});
        Object[] params = new Object[]{ticketType};

        TicketInfo ticket = (TicketInfo) new PreparedSentence(sessionDB,
                "SELECT "
                + "T.ID, "
                + "T.TICKETTYPE, "
                + "T.TICKETID, "
                + "COALESCE(T.DATENEW, R.DATENEW), "
                + "COALESCE(T.MONEY, R.MONEY), "
                + "R.ATTRIBUTES, "
                + "T.PERSON, "
                + "COALESCE(T.PERSON_NAME, P.NAME), "
                + "T.CUSTOMER, "
                + "T.STATUS "
                + "FROM tickets T "
                + "LEFT OUTER JOIN receipts R ON R.ID = T.ID "
                + "LEFT OUTER JOIN people P ON T.PERSON = P.ID "
                + "WHERE T.TICKETTYPE = ?  "
                + "ORDER BY COALESCE(T.DATENEW, R.DATENEW) DESC LIMIT 1",
                serialWriter,
                new SerializerReadClass(TicketInfo.class))
                .find(params);

        setTicketData(ticket);

        return ticket;
    }

    public DataLogicCustomers getDataLogicCustomers() {
        if (app != null) {
            try {
                return app.getBean(DataLogicCustomers.class);
            } catch (BeanFactoryException ignored) {
            }
        }
        DataLogicCustomers fallback = new DataLogicCustomers();
        fallback.init(sessionDB);
        return fallback;
    }

    public DataLogicCustomers getCustomerDataLogic() {
        return getDataLogicCustomers();
    }

    private void setTicketData(TicketInfo ticket) throws BasicException {
        if (ticket != null) {
            loadTicketHeaderMetadata(ticket);

            // 1. Hydrate immutable customer snapshot from ticketcustomers (zero live join),
            //    with fallback to live customers table for legacy pre-v5.1.0 tickets.
            CustomerInfoExt customerSnapshot = loadTicketCustomerSnapshot(ticket.getId());
            if (customerSnapshot != null) {
                ticket.setCustomer(customerSnapshot);
            } else {
                String customerid = ticket.getCustomerId();
                if (customerid != null) {
                    ticket.setCustomer(getCustomerDataLogic().findCustomerInfoExtById(customerid));
                }
            }

            // 2. Hydrate ticket lines using frozen v5.1.0 snapshot columns via COALESCE,
            //    falling back to live taxes only when legacy rows have NULL snapshot columns.
            ticket.setLines(new PreparedSentence(sessionDB,
                    "SELECT L.TICKET, L.LINE, L.PRODUCT, L.ATTRIBUTESETINSTANCE_ID, "
                    + "L.UNITS, L.PRICE, L.TAXID, "
                    + "COALESCE(L.TAX_NAME, T.NAME), "
                    + "COALESCE(L.TAX_CATEGORY_ID, T.CATEGORY), "
                    + "T.CUSTCATEGORY, "
                    + "T.PARENTID, "
                    + "COALESCE(L.TAX_RATE, T.RATE), "
                    + "COALESCE(L.TAX_RATE_CASCADE, T.RATECASCADE), "
                    + "COALESCE(L.TAX_RATE_ORDER, T.RATEORDER), "
                    + "L.ATTRIBUTES "
                    + "FROM ticketlines L "
                    + "LEFT OUTER JOIN taxes T ON L.TAXID = T.ID "
                    + "WHERE L.TICKET = ? ORDER BY L.LINE",
                    SerializerWriteString.INSTANCE,
                    new SerializerReadClass(TicketLineInfo.class)).list(ticket.getId()));

            // 3. Hydrate payments
            ticket.setPayments(new PreparedSentence(sessionDB,
                    "SELECT PAYMENT, TOTAL, TRANSID, TENDERED, CARDNAME FROM payments WHERE RECEIPT = ?",
                    SerializerWriteString.INSTANCE,
                    new SerializerReadClass(PaymentInfoTicket.class)).list(ticket.getId()));

            // 4. Hydrate precomputed immutable tax summaries from tickettaxes
            List<TicketTaxInfo> taxSummaries = loadTicketTaxSummaries(ticket.getId());
            if (!taxSummaries.isEmpty()) {
                ticket.setTaxes(taxSummaries);
            }

            // 5. Hydrate cryptographic/regional security proofs from ticketsecurity
            List<TicketSecurityRecord> securityRecords = loadTicketSecurityRecords(ticket.getId());
            if (!securityRecords.isEmpty()) {
                ticket.setSecurityRecords(securityRecords);
            }

            // 6. Hydrate originating/linked document references from ticket_references
            DocumentSeriesService seriesService = getDocumentSeriesService();
            if (seriesService != null) {
                List<TicketReference> references = seriesService.findTicketReferences(ticket.getId());
                if (!references.isEmpty()) {
                    ticket.setTicketReferences(references);
                }
            }
        }
    }

    /**
     * Saves and commits a finalized ticket using an immutable command record.
     *
     * @param command save ticket command
     * @throws BasicException on persistence error
     */
    @Override
    public final void saveTicket(final SaveTicketCommand command) throws BasicException {
        Objects.requireNonNull(command, "command cannot be null");
        final TicketInfo ticket = command.ticket();
        final String location = command.location();

        Transaction t = new Transaction(sessionDB) {
            @Override
            public Object transact() throws BasicException {

                // Set Receipt Id
                if (ticket.getTicketId() == 0) {
                    switch (ticket.getTicketType()) {
                        case TicketInfo.RECEIPT_NORMAL:
                            ticket.setTicketId(getNextTicketIndex());
                            break;
                        case TicketInfo.RECEIPT_REFUND:
                            ticket.setTicketId(getNextTicketRefundIndex());
                            break;
                        case TicketInfo.RECEIPT_PAYMENT:
                            ticket.setTicketId(getNextTicketPaymentIndex());
                            break;
                        case TicketInfo.RECEIPT_NOSALE:
                            ticket.setTicketId(getNextTicketPaymentIndex());
                            break;
                        case TicketInfo.RECEIPT_PREVIEW:
                            ticket.setTicketId(getNextTicketPaymentIndex());
                            break;
                        default:
                            throw new BasicException(
                                    "Ticket with unsupported TicketType. TicketType is: "
                                    + ticket.getTicketType());
                    }
                }

                // Ensure finalized timestamp is populated prior to series allocation & snapshot generation
                if (ticket.getFinalizedAt() == null) {
                    ticket.setFinalizedAt(ticket.getDate() != null ? ticket.getDate().toInstant() : Instant.now());
                }

                // Atomic Document Number Series (#87) allocation inside the checkout transaction
                // (idempotency guard: skip if docNumber is already assigned; graceful fallback if no series configured)
                if (ticket.getDocNumber() == null || ticket.getDocNumber().isBlank()) {
                    String resolvedDocType = resolveDocumentTypeForTicket(ticket);
                    DocumentSeriesService seriesService = getDocumentSeriesService();
                    if (resolvedDocType != null && seriesService != null) {
                        var allocateCmd = new AllocateDocumentNumberCommand(
                                resolvedDocType,
                                DocumentSeriesInfo.DEFAULT_COMPANY,
                                location,
                                ticket.getHost(),
                                ticket.getFinalizedAt(),
                                ZoneId.systemDefault()
                        );
                        var maybeIssued = seriesService.tryAllocateNext(allocateCmd);
                        if (maybeIssued.isPresent()) {
                            IssuedDocumentNumber issued = maybeIssued.get();
                            ticket.setDocSeriesId(issued.seriesId());
                            ticket.setDocType(issued.docType());
                            ticket.setDocNumber(issued.formattedNumber());
                        }
                    }
                }

                // Resolve optional human-readable category names (best-effort)
                Map<String, String> productCategoryNames = loadCategoryNameMap();
                Map<String, String> taxCategoryNames = loadTaxCategoryNameMap();
                String customerTaxCategoryName = ticket.getCustomer() != null
                        ? loadCustomerTaxCategoryName(ticket.getCustomer().getTaxCustCategoryID())
                        : null;

                // Build canonical WORM TicketSnapshot
                TicketSnapshot snapshot = TicketSnapshotFactory.fromTicket(
                        ticket, productCategoryNames, taxCategoryNames, customerTaxCategoryName);

                // Ticket Properties
                byte[] properties = null;
                try {
                    ByteArrayOutputStream o = new ByteArrayOutputStream();
                    ticket.getProperties().storeToXML(o, AppLocal.APP_NAME, "UTF-8");
                    properties = o.toByteArray();
                }
                catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Cannot convert ticket properties to XML ", e);
                }

                // Receipt Writer (legacy compatibility)
                SerializerWrite<Object[]> sw = new SerializerWriteBasicExt(
                        new Datas[]{Datas.STRING, Datas.STRING, Datas.TIMESTAMP, Datas.BYTES,
                            Datas.STRING},
                        new int[]{0, 1, 2, 3, 4});
                Object[] params = new Object[]{
                    ticket.getId(),
                    ticket.getActiveCash(),
                    ticket.getDate(),
                    properties,
                    ticket.getProperty("person")};

                new PreparedSentence(sessionDB,
                        "INSERT INTO receipts (ID, MONEY, DATENEW, ATTRIBUTES, PERSON) VALUES (?, ?, ?, ?, ?)",
                        sw)
                        .exec(params);

                // Immutable Ticket Header (legacy 6 + v5.1.0 snapshot & Document Series #87 columns)
                new PreparedSentence(sessionDB,
                        "INSERT INTO tickets ("
                        + "ID, TICKETTYPE, TICKETID, PERSON, CUSTOMER, STATUS, "
                        + "MONEY, DATENEW, HOST, PERSON_NAME, "
                        + "SUBTOTAL, TAX_TOTAL, DISCOUNT_TOTAL, TOTAL, ARTICLES_COUNT, CURRENCY_CODE, "
                        + "DOC_SERIES_ID, DOC_TYPE, DOC_NUMBER, PARENT_TICKET_ID, FINALIZED_AT"
                        + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        SerializerWriteParams.INSTANCE)
                        .exec(new DataParams() {
                            @Override
                            public void writeValues() throws BasicException {
                                setString(1, snapshot.id());
                                setInt(2, snapshot.ticketType());
                                setInt(3, snapshot.ticketId());
                                setString(4, snapshot.personId());
                                setString(5, ticket.getCustomerId());
                                setInt(6, snapshot.status());
                                setString(7, snapshot.money());
                                setTimestamp(8, snapshot.dateNew() != null ? Date.from(snapshot.dateNew()) : null);
                                setString(9, snapshot.host());
                                setString(10, snapshot.personName());
                                setDouble(11, toDouble(snapshot.subtotal()));
                                setDouble(12, toDouble(snapshot.taxTotal()));
                                setDouble(13, toDouble(snapshot.discountTotal()));
                                setDouble(14, toDouble(snapshot.total()));
                                setDouble(15, toDouble(snapshot.articlesCount()));
                                setString(16, snapshot.currencyCode());
                                setString(17, snapshot.docSeriesId());
                                setString(18, snapshot.docType());
                                setString(19, snapshot.docNumber());
                                setString(20, snapshot.parentTicketId());
                                setTimestamp(21, snapshot.finalizedAt() != null ? Date.from(snapshot.finalizedAt()) : null);
                            }
                        });

                // Ticket: Update status on original sale ticket (fixed parameter order: STATUS, TICKETID)
                if (ticket.getTicketType() == TicketInfo.RECEIPT_REFUND && ticket.getTicketStatus() > 0) {
                    new PreparedSentence(sessionDB,
                            "UPDATE tickets SET STATUS = ? "
                            + "WHERE TICKETTYPE = 0 AND TICKETID = ?",
                            SerializerWriteParams.INSTANCE)
                            .exec(new DataParams() {
                                @Override
                                public void writeValues() throws BasicException {
                                    setInt(1, ticket.getTicketStatus());
                                    setInt(2, ticket.getTicketId());
                                }
                            });
                }

                // Immutable Ticket Lines (legacy 8 + v5.1.0 frozen product, cost, category, tax & line totals)
                SentenceExec ticketlineinsert = new PreparedSentence(sessionDB,
                        "INSERT INTO ticketlines ("
                        + "TICKET, LINE, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, TAXID, ATTRIBUTES, "
                        + "PRODUCT_REFERENCE, PRODUCT_CODE, PRODUCT_NAME, PRODUCT_CATEGORY_ID, PRODUCT_CATEGORY_NAME, "
                        + "PRODUCT_PRICEBUY, PRODUCT_IS_SERVICE, "
                        + "TAX_NAME, TAX_CATEGORY_ID, TAX_CATEGORY_NAME, TAX_RATE, TAX_RATE_CASCADE, TAX_RATE_ORDER, "
                        + "LINE_SUBTOTAL, LINE_TAX, LINE_TOTAL"
                        + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        SerializerWriteParams.INSTANCE);

                List<TicketLineInfo> sourceLines = ticket.getLines();
                List<TicketLineSnapshot> lineSnapshots = snapshot.lines();
                for (int i = 0; i < sourceLines.size(); i++) {
                    final TicketLineInfo l = sourceLines.get(i);
                    final TicketLineSnapshot ls = lineSnapshots.get(i);
                    final byte[] lineAttributes = serializeLineAttributes(l);
                    ticketlineinsert.exec(new DataParams() {
                        @Override
                        public void writeValues() throws BasicException {
                            setString(1, ls.ticketId());
                            setInt(2, ls.lineNumber());
                            setString(3, ls.productId());
                            setString(4, ls.attributeSetInstanceId());
                            setDouble(5, toDouble(ls.units()));
                            setDouble(6, toDouble(ls.unitPrice()));
                            setString(7, ls.taxId());
                            setBytes(8, lineAttributes);
                            setString(9, ls.productReference());
                            setString(10, ls.productCode());
                            setString(11, ls.productName());
                            setString(12, ls.productCategoryId());
                            setString(13, ls.productCategoryName());
                            setDouble(14, toDouble(ls.productPriceBuy()));
                            setBoolean(15, ls.productIsService());
                            setString(16, ls.taxName());
                            setString(17, ls.taxCategoryId());
                            setString(18, ls.taxCategoryName());
                            setDouble(19, toDouble(ls.taxRate()));
                            setBoolean(20, ls.taxRateCascade());
                            setInt(21, ls.taxRateOrder());
                            setDouble(22, toDouble(ls.lineSubtotal()));
                            setDouble(23, toDouble(ls.lineTax()));
                            setDouble(24, toDouble(ls.lineTotal()));
                        }
                    });

                    if (ticket.getTicketType() != TicketInfo.RECEIPT_PREVIEW
                            && l.getProductID() != null && l.isProductService() != true) {
                        getStockService().recordStockMovement(RecordStockMovementCommand.of(
                            UUID.randomUUID().toString(),
                            ticket.getDate(),
                            l.getMultiply() < 0.0
                            ? (Integer) MovementReason.IN_REFUND.getKey()
                            : (Integer) MovementReason.OUT_SALE.getKey(),
                            location,
                            l.getProductID(),
                            l.getProductAttSetInstId(),
                            -l.getMultiply(),
                            l.getPrice(),
                            ticket.getUser().getName()
                        ));
                    }
                }

                // Native-style workflow approximation for Openbravo POS database persistence
                SentenceExec paymentinsert = new PreparedSentence(sessionDB,
                        "INSERT INTO payments (ID, RECEIPT, PAYMENT, TOTAL, TRANSID, RETURNMSG, TENDERED, CARDNAME, VOUCHER) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        SerializerWriteParams.INSTANCE);

                // Direct iteration over the ticket's native payment list
                for (PaymentInfo p : ticket.getPayments()) {

                    final String paymentMethod = p.getName();
                    final double paymentTotal = p.getTotal();
                    final double paymentTendered = p.getPaid(); // Or getTendered() depending on version fork
                    final String paymentCardName = p.getCardName();
                    final String paymentVoucherNumber = p.getVoucher();
                    final String paymentReturnMsg = ticket.getReturnMessage();

                    // Directly execute SQL Insert for each individual payment line item
                    paymentinsert.exec(new DataParams() {
                        @Override
                        public void writeValues() throws BasicException {
                            setString(1, UUID.randomUUID().toString());
                            setString(2, ticket.getId());
                            setString(3, paymentMethod);         // Stores "ccard", "ccard", "voucherin" on separate lines
                            setDouble(4, paymentTotal);          // Individual value for each respective card/voucher
                            setString(5, ticket.getTransactionID());
                            setBytes(6, Formats.BYTEA.parseValue(paymentReturnMsg));
                            setDouble(7, paymentTendered);
                            setString(8, paymentCardName);       // "Visa" on line 1, "Mastercard" on line 2
                            setString(9, paymentVoucherNumber);  // Voucher A on line 1, Voucher B on line 2
                        }
                    });

                    // Voucher Deactivation Logic (Executed on an isolated per-line basis)
                    if (paymentVoucherNumber != null) {
                        updateVoucherNonActive(paymentVoucherNumber);
                    }

                    // Customer Debt / Account Receivable Ledger Logic
                    if (isPaymentMethodCustomerDebt(paymentMethod)) {
                        ticket.getCustomer().updateCurDebt(paymentTotal, ticket.getDate());

                        updateCustomerDebt(
                                ticket.getCustomer().getId(),
                                ticket.getCustomer().getAccdebt(),
                                ticket.getCustomer().getCurdate()
                        );
                    }
                }

                // Immutable per-tax breakdown (tickettaxes) + dual-write to legacy taxlines
                for (TicketTaxSnapshot taxSnap : snapshot.taxes()) {
                    insertTicketTaxSnapshot(taxSnap);
                    insertTicketTaxLine(
                            taxSnap.ticketId(),
                            taxSnap.taxId(),
                            toDouble(taxSnap.base()),
                            toDouble(taxSnap.amount())
                    );
                }

                // Immutable 1:0..1 customer snapshot (ticketcustomers)
                if (snapshot.customer() != null) {
                    insertTicketCustomerSnapshot(snapshot.customer());
                }

                // Pluggable security proofs (ticketsecurity) with hash chaining
                String previousHash = findLatestWormHash();
                List<TicketSecurityRecord> securityRecords = ticketSecurityRegistry.signAll(
                        TicketSecurityContext.of(snapshot, previousHash)
                );
                for (TicketSecurityRecord secRecord : securityRecords) {
                    insertTicketSecurityRecord(secRecord);
                }
                ticket.setSecurityRecords(securityRecords);

                // Persist linked document references (e.g. Ticket Preview / Consulta de Mesa -> Paid Invoice)
                List<TicketReference> refs = ticket.getTicketReferences();
                if (!refs.isEmpty()) {
                    DocumentSeriesService seriesService = getDocumentSeriesService();
                    if (seriesService != null) {
                        for (TicketReference ref : refs) {
                            TicketReference normalized = ticket.getId().equals(ref.ticketId())
                                    ? ref
                                    : new TicketReference(
                                            ref.id(),
                                            ticket.getId(),
                                            ref.refTicketId(),
                                            ref.refDocType(),
                                            ref.refDocNumber(),
                                            ref.refDocDate(),
                                            ref.relationType(),
                                            ref.createdAt());
                            seriesService.addTicketReference(normalized);
                        }
                    }
                }

                return null;
            }
        };

        t.execute();
    }

    @Override
    public final void saveTicket(final TicketInfo ticket, final String location) throws BasicException {
        saveTicket(new SaveTicketCommand(ticket, location));
    }

    private int insertTicketTaxLine(String ticketId, String taxId, Double taxableAmount, Double taxAmount) throws BasicException {

        // TAX Lines
        SentenceExec taxlinesinsert = new PreparedSentence(sessionDB,
                "INSERT INTO taxlines (ID, RECEIPT, TAXID, BASE, AMOUNT) VALUES (?, ?, ?, ?, ?)",
                SerializerWriteParams.INSTANCE);

        return taxlinesinsert.exec(new DataParams() {
            @Override
            public void writeValues() throws BasicException {
                setString(1, UUID.randomUUID().toString());
                setString(2, ticketId);
                setString(3, taxId);
                setDouble(4, taxableAmount);
                setDouble(5, taxAmount);
            }
        });
    }

    private void insertTicketTaxSnapshot(final TicketTaxSnapshot taxSnap) throws BasicException {
        new PreparedSentence(sessionDB,
                "INSERT INTO tickettaxes ("
                + "ID, TICKET, TAXID, TAX_NAME, TAX_CATEGORY_ID, TAX_CATEGORY_NAME, "
                + "TAX_RATE, RATE_CASCADE, RATE_ORDER, LINE_COUNT, BASE, AMOUNT, TOTAL"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                SerializerWriteParams.INSTANCE)
                .exec(new DataParams() {
                    @Override
                    public void writeValues() throws BasicException {
                        setString(1, taxSnap.id());
                        setString(2, taxSnap.ticketId());
                        setString(3, taxSnap.taxId());
                        setString(4, taxSnap.taxName());
                        setString(5, taxSnap.taxCategoryId());
                        setString(6, taxSnap.taxCategoryName());
                        setDouble(7, toDouble(taxSnap.taxRate()));
                        setBoolean(8, taxSnap.rateCascade());
                        setInt(9, taxSnap.rateOrder());
                        setInt(10, taxSnap.lineCount());
                        setDouble(11, toDouble(taxSnap.base()));
                        setDouble(12, toDouble(taxSnap.amount()));
                        setDouble(13, toDouble(taxSnap.total()));
                    }
                });
    }

    private void insertTicketCustomerSnapshot(final TicketCustomerSnapshot custSnap) throws BasicException {
        new PreparedSentence(sessionDB,
                "INSERT INTO ticketcustomers ("
                + "TICKET, CUSTOMER_ID, SEARCHKEY, TAXID, NAME, TAXCATEGORY_ID, TAXCATEGORY_NAME, "
                + "CARD, ADDRESS, ADDRESS2, POSTAL, CITY, REGION, COUNTRY, EMAIL, PHONE, IS_VIP, DISCOUNT"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                SerializerWriteParams.INSTANCE)
                .exec(new DataParams() {
                    @Override
                    public void writeValues() throws BasicException {
                        setString(1, custSnap.ticketId());
                        setString(2, custSnap.customerId());
                        setString(3, custSnap.searchKey());
                        setString(4, custSnap.taxId());
                        setString(5, custSnap.name());
                        setString(6, custSnap.taxCategoryId());
                        setString(7, custSnap.taxCategoryName());
                        setString(8, custSnap.card());
                        setString(9, custSnap.address());
                        setString(10, custSnap.address2());
                        setString(11, custSnap.postal());
                        setString(12, custSnap.city());
                        setString(13, custSnap.region());
                        setString(14, custSnap.country());
                        setString(15, custSnap.email());
                        setString(16, custSnap.phone());
                        setBoolean(17, custSnap.vip());
                        setDouble(18, toDouble(custSnap.discount()));
                    }
                });
    }

    private void insertTicketSecurityRecord(final TicketSecurityRecord sec) throws BasicException {
        new PreparedSentence(sessionDB,
                "INSERT INTO ticketsecurity ("
                + "ID, TICKET, REGION_CODE, SCHEME, ALGORITHM, HASH_VALUE, PREV_HASH, "
                + "KEY_VERSION, SIGNED_PAYLOAD, METADATA_JSON, CREATED_AT"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                SerializerWriteParams.INSTANCE)
                .exec(new DataParams() {
                    @Override
                    public void writeValues() throws BasicException {
                        setString(1, sec.id());
                        setString(2, sec.ticketId());
                        setString(3, sec.regionCode());
                        setString(4, sec.scheme());
                        setString(5, sec.algorithm());
                        setString(6, sec.hashValue());
                        setString(7, sec.prevHash());
                        setString(8, sec.keyVersion());
                        setString(9, sec.signedPayload());
                        setString(10, sec.metadataJson());
                        setTimestamp(11, Date.from(sec.createdAt()));
                    }
                });
    }

    private String findLatestWormHash() {
        try {
            Object hash = new PreparedSentence(sessionDB,
                    "SELECT HASH_VALUE FROM ticketsecurity "
                    + "WHERE REGION_CODE = ? AND SCHEME = ? "
                    + "ORDER BY CREATED_AT DESC LIMIT 1",
                    new SerializerWriteBasic(new Datas[]{Datas.STRING, Datas.STRING}),
                    SerializerReadString.INSTANCE)
                    .find(WormSha256SecurityProvider.REGION_GLOBAL, WormSha256SecurityProvider.SCHEME_WORM_SHA256);
            return hash instanceof String s ? s : null;
        } catch (BasicException e) {
            LOGGER.log(Level.FINE, "Could not query latest WORM hash; defaulting to GENESIS", e);
            return null;
        }
    }

    private void loadTicketHeaderMetadata(final TicketInfo ticket) throws BasicException {
        Object[] row = (Object[]) new PreparedSentence(sessionDB,
                "SELECT HOST, CURRENCY_CODE, DOC_SERIES_ID, DOC_TYPE, DOC_NUMBER, "
                + "PARENT_TICKET_ID, FINALIZED_AT, DISCOUNT_TOTAL "
                + "FROM tickets WHERE ID = ?",
                SerializerWriteString.INSTANCE,
                new SerializerReadBasic(new Datas[]{
                    Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                    Datas.STRING, Datas.STRING, Datas.TIMESTAMP, Datas.DOUBLE
                }))
                .find(ticket.getId());
        if (row != null) {
            if (row[0] instanceof String host && !host.isBlank()) {
                ticket.setHost(host);
            }
            if (row[1] instanceof String currency) {
                ticket.setCurrencyCode(currency);
            }
            if (row[2] instanceof String seriesId) {
                ticket.setDocSeriesId(seriesId);
            }
            if (row[3] instanceof String docType) {
                ticket.setDocType(docType);
            }
            if (row[4] instanceof String docNumber) {
                ticket.setDocNumber(docNumber);
            }
            if (row[5] instanceof String parentId) {
                ticket.setParentTicketId(parentId);
            }
            if (row[6] instanceof Date finalizedAt) {
                ticket.setFinalizedAt(finalizedAt.toInstant());
            }
            if (row[7] instanceof Double discount) {
                ticket.setDiscountTotal(discount);
            }
        }
    }

    private CustomerInfoExt loadTicketCustomerSnapshot(final String ticketId) throws BasicException {
        return (CustomerInfoExt) new PreparedSentence(sessionDB,
                "SELECT CUSTOMER_ID, SEARCHKEY, TAXID, NAME, TAXCATEGORY_ID, CARD, "
                + "ADDRESS, ADDRESS2, POSTAL, CITY, REGION, COUNTRY, EMAIL, PHONE, IS_VIP, DISCOUNT "
                + "FROM ticketcustomers WHERE TICKET = ?",
                SerializerWriteString.INSTANCE,
                (DataRead dr) -> {
                    CustomerInfoExt c = new CustomerInfoExt(dr.getString(1));
                    c.setSearchkey(dr.getString(2));
                    c.setTaxid(dr.getString(3));
                    c.setName(dr.getString(4));
                    c.setTaxCustCategoryID(dr.getString(5));
                    c.setCard(dr.getString(6));
                    c.setAddress(dr.getString(7));
                    c.setAddress2(dr.getString(8));
                    c.setPostal(dr.getString(9));
                    c.setCity(dr.getString(10));
                    c.setRegion(dr.getString(11));
                    c.setCountry(dr.getString(12));
                    c.setEmail(dr.getString(13));
                    c.setPhone(dr.getString(14));
                    Boolean vip = dr.getBoolean(15);
                    c.setisVIP(vip != null && vip);
                    c.setDiscount(dr.getDouble(16));
                    return c;
                })
                .find(ticketId);
    }

    @SuppressWarnings("unchecked")
    private List<TicketTaxInfo> loadTicketTaxSummaries(final String ticketId) throws BasicException {
        return new PreparedSentence(sessionDB,
                "SELECT TAXID, TAX_NAME, TAX_CATEGORY_ID, TAX_CATEGORY_NAME, "
                + "TAX_RATE, RATE_CASCADE, RATE_ORDER, LINE_COUNT, BASE, AMOUNT "
                + "FROM tickettaxes WHERE TICKET = ? ORDER BY TAXID",
                SerializerWriteString.INSTANCE,
                (DataRead dr) -> {
                    Boolean cascade = dr.getBoolean(6);
                    Double rate = dr.getDouble(5);
                    TaxInfo tax = new TaxInfo(
                            dr.getString(1),
                            dr.getString(2),
                            dr.getString(3),
                            null,
                            null,
                            rate != null ? rate : 0.0,
                            cascade != null && cascade,
                            dr.getInt(7)
                    );
                    Integer lineCount = dr.getInt(8);
                    Double base = dr.getDouble(9);
                    Double amount = dr.getDouble(10);
                    return new TicketTaxInfo(
                            tax,
                            dr.getString(4),
                            lineCount != null ? lineCount : 0,
                            base != null ? base : 0.0,
                            amount != null ? amount : 0.0
                    );
                })
                .list(ticketId);
    }

    @SuppressWarnings("unchecked")
    private List<TicketSecurityRecord> loadTicketSecurityRecords(final String ticketId) throws BasicException {
        return new PreparedSentence(sessionDB,
                "SELECT ID, TICKET, REGION_CODE, SCHEME, ALGORITHM, HASH_VALUE, PREV_HASH, "
                + "KEY_VERSION, SIGNED_PAYLOAD, METADATA_JSON, CREATED_AT "
                + "FROM ticketsecurity WHERE TICKET = ? ORDER BY CREATED_AT ASC",
                SerializerWriteString.INSTANCE,
                (DataRead dr) -> {
                    Date created = dr.getTimestamp(11);
                    return new TicketSecurityRecord(
                            dr.getString(1),
                            dr.getString(2),
                            dr.getString(3),
                            dr.getString(4),
                            dr.getString(5),
                            dr.getString(6),
                            dr.getString(7),
                            dr.getString(8),
                            dr.getString(9),
                            dr.getString(10),
                            created != null ? created.toInstant() : Instant.EPOCH
                    );
                })
                .list(ticketId);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> loadCategoryNameMap() {
        Map<String, String> map = new HashMap<>();
        try {
            List<Object[]> rows = new StaticSentence(sessionDB,
                    "SELECT ID, NAME FROM categories",
                    null,
                    new SerializerReadBasic(new Datas[]{Datas.STRING, Datas.STRING}))
                    .list();
            for (Object[] row : rows) {
                if (row[0] instanceof String id && row[1] instanceof String name) {
                    map.put(id, name);
                }
            }
        } catch (BasicException e) {
            LOGGER.log(Level.FINE, "Could not resolve category names for ticket snapshot", e);
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> loadTaxCategoryNameMap() {
        Map<String, String> map = new HashMap<>();
        try {
            List<Object[]> rows = new StaticSentence(sessionDB,
                    "SELECT ID, NAME FROM taxcategories",
                    null,
                    new SerializerReadBasic(new Datas[]{Datas.STRING, Datas.STRING}))
                    .list();
            for (Object[] row : rows) {
                if (row[0] instanceof String id && row[1] instanceof String name) {
                    map.put(id, name);
                }
            }
        } catch (BasicException e) {
            LOGGER.log(Level.FINE, "Could not resolve tax category names for ticket snapshot", e);
        }
        return map;
    }

    private String loadCustomerTaxCategoryName(String taxCustCatId) {
        if (taxCustCatId == null || taxCustCatId.isBlank()) {
            return null;
        }
        try {
            Object name = new PreparedSentence(sessionDB,
                    "SELECT NAME FROM taxcustcategories WHERE ID = ?",
                    SerializerWriteString.INSTANCE,
                    SerializerReadString.INSTANCE)
                    .find(taxCustCatId);
            return name instanceof String s ? s : null;
        } catch (BasicException e) {
            LOGGER.log(Level.FINE, "Could not resolve customer tax category name for ticket snapshot", e);
            return null;
        }
    }

    private static byte[] serializeLineAttributes(TicketLineInfo line) throws BasicException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            line.getProperties().storeToXML(o, AppLocal.APP_NAME, "UTF-8");
            return o.toByteArray();
        } catch (IOException e) {
            throw new BasicException(e);
        }
    }

    private static String resolveDocumentTypeForTicket(TicketInfo ticket) {
        if (ticket.getDocType() != null && !ticket.getDocType().isBlank()) {
            return ticket.getDocType().trim();
        }
        return switch (ticket.getTicketType()) {
            case TicketInfo.RECEIPT_NORMAL -> {
                boolean hasCustomerTaxId = ticket.getCustomer() != null
                        && ticket.getCustomer().getTaxid() != null
                        && !ticket.getCustomer().getTaxid().isBlank();
                yield hasCustomerTaxId
                        ? DocumentType.SALE_INVOICE.code()
                        : DocumentType.SALE_SIMPLIFIED.code();
            }
            case TicketInfo.RECEIPT_REFUND -> DocumentType.SALE_CREDIT_NOTE.code();
            case TicketInfo.RECEIPT_PAYMENT -> DocumentType.TREASURY_RECEIPT.code();
            case TicketInfo.RECEIPT_PREVIEW -> DocumentType.SALE_TICKET_PREVIEW.code();
            default -> null;
        };
    }

    private static Double toDouble(BigDecimal value) {
        return value != null ? value.doubleValue() : null;
    }

    private int updateVoucherNonActive(String voucherNumber) throws BasicException {
        return getVoucherService().deactivateVoucher(voucherNumber);
    }

    private boolean isPaymentMethodCustomerDebt(String paymentMethod) {
        return PAYMENT_METHOD_DEBT.equals(paymentMethod) || PAYMENT_METHOD_DEBTPAID.equals(paymentMethod);
    }

    /**
     * Deletes a ticket and reverses stock/payment side-effects using an immutable command record.
     *
     * @param command delete ticket command
     * @throws BasicException on persistence error
     */
    @Override
    public final void deleteTicket(final DeleteTicketCommand command) throws BasicException {
        Objects.requireNonNull(command, "command cannot be null");
        final TicketInfo ticket = command.ticket();
        final String location = command.location();

        Transaction t;
        t = new Transaction(sessionDB) {
            @Override
            public Object transact() throws BasicException {

                // update the inventory
                Date nowDate = new Date();
                for (int ticketLineNumber = 0; ticketLineNumber < ticket.getLinesCount(); ticketLineNumber++) {

                    if (ticket.getLine(ticketLineNumber).getProductID() != null) {
                        getStockService().recordStockMovement(RecordStockMovementCommand.of(
                            UUID.randomUUID().toString(),
                            nowDate,
                            ticket.getLine(ticketLineNumber).getMultiply() >= 0.0
                            ? (Integer) MovementReason.IN_REFUND.getKey()
                            : (Integer) MovementReason.OUT_SALE.getKey(),
                            location,
                            ticket.getLine(ticketLineNumber).getProductID(),
                            ticket.getLine(ticketLineNumber).getProductAttSetInstId(),
                            ticket.getLine(ticketLineNumber).getMultiply(),
                            ticket.getLine(ticketLineNumber).getPrice(),
                            ticket.getUser().getName()
                        ));
                    }
                    // For productBundle
                    List<ProductsBundleInfo> bundle = getProductsBundle((String) ticket.getLine(ticketLineNumber).getProductID());

                    if (bundle.size() > 0) {
                        for (ProductsBundleInfo bundleComponent : bundle) {
                            ProductInfoExt bundleProduct = getProductInfoExtById(
                                    bundleComponent.getProductBundleId());

                            getStockService().recordStockMovement(RecordStockMovementCommand.of(
                                UUID.randomUUID().toString(),
                                nowDate,
                                ticket.getLine(ticketLineNumber).getMultiply()
                                * bundleComponent
                                .getQuantity() >= 0.0
                                ? (Integer) MovementReason.IN_REFUND
                                .getKey()
                                : (Integer) MovementReason.OUT_SALE
                                .getKey(),
                                location,
                                bundleComponent.getProductBundleId(),
                                null,
                                ticket.getLine(ticketLineNumber).getMultiply()
                                * bundleComponent.getQuantity(),
                                bundleProduct.getPriceSell(),
                                ticket.getUser().getName()
                            ));
                        }
                    }
                }

                // update customer debts
                for (PaymentInfo p : ticket.getPayments()) {
                    if (isPaymentMethodCustomerDebt(p.getName())) {

                        // udate customer fields...
                        ticket.getCustomer().updateCurDebt(-p.getTotal(), ticket.getDate());

                        // save customer fields...
                        updateCustomerDebt(
                                ticket.getCustomer().getId(),
                                ticket.getCustomer().getAccdebt(),
                                ticket.getCustomer().getCurdate()
                        );
                    }
                }

                // and delete the receipt and immutable child rows (respecting ON DELETE RESTRICT FKs)
                new StaticSentence(sessionDB,
                        "DELETE FROM ticket_references WHERE TICKET_ID = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM ticketsecurity WHERE TICKET = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM ticketcustomers WHERE TICKET = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM tickettaxes WHERE TICKET = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM taxlines WHERE RECEIPT = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM payments WHERE RECEIPT = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM ticketlines WHERE TICKET = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM tickets WHERE ID = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                new StaticSentence(sessionDB,
                        "DELETE FROM receipts WHERE ID = ?",
                        SerializerWriteString.INSTANCE).exec(ticket.getId());
                return null;
            }
        };
        t.execute();
    }

    @Override
    public final void deleteTicket(final TicketInfo ticket, final String location) throws BasicException {
        deleteTicket(new DeleteTicketCommand(ticket, location));
    }

    /**
     *
     * @throws BasicException
     */
    public final void resetPickup() throws BasicException {

        sessionDB.DB.resetSequenceSentence(sessionDB, "pickup_number").exec(0);
    }

    /**
     *
     * @return @throws BasicException
     */
    public final Integer getNextPickupIndex() throws BasicException {
        return (Integer) sessionDB.DB.getSequenceSentence(sessionDB, "pickup_number").find();
    }

    /**
     *
     * @return @throws BasicException
     */
    public final Integer getNextTicketIndex() throws BasicException {
        return (Integer) sessionDB.DB.getSequenceSentence(sessionDB, "ticketsnum").find();
    }

    /**
     *
     * @return @throws BasicException
     */
    public final Integer getNextTicketRefundIndex() throws BasicException {
        return (Integer) sessionDB.DB.getSequenceSentence(sessionDB, "ticketsnum_refund").find();
    }

    /**
     *
     * @return @throws BasicException
     * @deprecated Use {@link DataLogicPayments#getNextTicketPaymentIndex()} instead.
     */
    @Deprecated
    public final Integer getNextTicketPaymentIndex() throws BasicException {
        return getDataLogicPayments().getNextTicketPaymentIndex();
    }

    // JG 3 Feb 16 - Product load speedup
    /**
     * @deprecated Use {@link CatalogService#getProductImage(String)} instead.
     */
    @Deprecated
    public final SentenceFind getProductImage() {
        return new PreparedSentence(sessionDB,
                "SELECT IMAGE FROM products WHERE ID = ?",
                SerializerWriteString.INSTANCE,
                (DataRead dr) -> ImageUtils.readImage(dr.getBytes(1)));
    }

    /**
     * @deprecated Use {@link CatalogService#getProductImage(String)} instead.
     */
    @Deprecated
    public final BufferedImage getProductImage(String imageId) {
        return getCatalogService().getProductImage(imageId);
    }

    /**
     *
     * @return
     * @deprecated Use {@link DataLogicCustomers#updateCustomerDebt(String, Double, Date)} instead.
     */
    @Deprecated
    public final int updateCustomerDebt(String customerId, Double accDebt, Date date) throws BasicException {
        return getDataLogicCustomers().updateCustomerDebt(customerId, accDebt, date);
    }

    /**
     * ProductBundle version
     *
     * @return
     */
    /**
     * @deprecated Use {@link DataLogicInventory#getStockDiaryInsert()} instead.
     */
    @Deprecated
    public final SentenceExec getStockDiaryInsert() {
        return getDataLogicInventory().getStockDiaryInsert();
    }

    /**
     * @deprecated Use {@link DataLogicInventory#getStockDiaryInsert1()} instead.
     */
    @Deprecated
    public final SentenceExec getStockDiaryInsert1() {
        return getDataLogicInventory().getStockDiaryInsert1();
    }

    /**
     * @deprecated Use {@link DataLogicInventory#saveStockDiary(ProductStockTransaction)} instead.
     */
    @Deprecated
    public final void saveStockDiary(ProductStockTransaction prodStock) throws BasicException {
        getDataLogicInventory().saveStockDiary(prodStock);
    }

    /**
     * @deprecated Use {@link DataLogicInventory#getStockDiaryDelete()} instead.
     */
    @Deprecated
    public final SentenceExec getStockDiaryDelete() {
        return getDataLogicInventory().getStockDiaryDelete();
    }

    /**
     *
     */
    private List<ProductsBundleInfo> getProductsBundle(String productId) throws BasicException {
        return new PreparedSentence(sessionDB,
                "SELECT ID, PRODUCT, PRODUCT_BUNDLE, QUANTITY FROM products_bundle WHERE PRODUCT = ?",
                SerializerWriteString.INSTANCE,
                ProductsBundleInfo.getSerializerRead()).list(productId);
    }

    private ProductInfoExt getProductInfoExtById(String productId) throws BasicException {
        return getCatalogService().getProductInfo(productId);
    }

    /**
     *
     * @return
     * @deprecated Use {@link DataLogicPayments#getPaymentMovementInsert()} instead.
     */
    @Deprecated
    public final SentenceExec getPaymentMovementInsert() {
        return getDataLogicPayments().getPaymentMovementInsert();
    }

    /**
     *
     * @return
     * @deprecated Use {@link DataLogicPayments#getPaymentMovementDelete()} instead.
     */
    @Deprecated
    public final SentenceExec getPaymentMovementDelete() {
        return getDataLogicPayments().getPaymentMovementDelete();
    }

    /**
     * @deprecated Use {@link DataLogicInventory#findProductStock(String, String, String)} instead.
     */
    @Deprecated
    public final double findProductStock(String warehouse, String id, String attsetinstid) throws BasicException {
        return getDataLogicInventory().findProductStock(warehouse, id, attsetinstid);
    }

    /**
     * Add all product from a category to Catalog
     *
     * @param categoryId
     * @return num added of products
     * @deprecated Use {@link CatalogService#addProductsToCatalogWithCategoryId(String)} instead.
     */
    @Deprecated
    public final int addProductsToCatalogWithCategoryId(String categoryId) throws BasicException {
        return getCatalogService().addProductsToCatalogWithCategoryId(categoryId);
    }

    /**
     *
     * @param categoryId
     * @return number of removed products
     * @deprecated Use {@link CatalogService#removeProductsFromCatalogWithCategoryId(String)} instead.
     */
    @Deprecated
    public final int removeProductsFromCatalogWithCategoryId(String categoryId) throws BasicException {
        return getCatalogService().removeProductsFromCatalogWithCategoryId(categoryId);
    }

    /**
     * @deprecated Use {@link TaxService#getTableTaxes()} instead.
     */
    @Deprecated
    public final TableDefinition<TaxInfo> getTableTaxes() {
        return getTaxService().getTableTaxes();
    }

    /**
     * @deprecated Use {@link TaxService#getTableTaxCustCategories()} instead.
     */
    @Deprecated
    public final TableDefinition<TaxCustCategoryInfo> getTableTaxCustCategories() {
        return getTaxService().getTableTaxCustCategories();
    }

    /**
     * @deprecated Use {@link TaxService#getTableTaxCategories()} instead.
     */
    @Deprecated
    public final TableDefinition<TaxCategoryInfo> getTableTaxCategories() {
        return getTaxService().getTableTaxCategories();
    }

    /**
     * @deprecated Use {@link DataLogicInventory#getTableLocations()} instead.
     */
    @Deprecated
    public final TableDefinition<LocationInfo> getTableLocations() {
        return getDataLogicInventory().getTableLocations();
    }

    /**
     * @deprecated Use {@link CatalogService#getUomInfoById(String)} instead.
     */
    @Deprecated
    public final UomInfo getUomInfoById(String id) throws BasicException {
        return getCatalogService().getUomInfoById(id);
    }

    /**
     * @deprecated Use {@link CatalogService#getTableUom()} instead.
     */
    @Deprecated
    public final TableDefinition<UomInfo> getTableUom() {
        return getCatalogService().getTableUom();
    }

    /**
     * @deprecated Use {@link CatalogService#getUomListAll()} instead.
     */
    @Deprecated
    public final SentenceList<UomInfo> getUomList() {
        return new StaticSentence<>(sessionDB, "SELECT ID, NAME FROM uom ORDER BY NAME", null,
                UomInfo.getSerializerRead());
    }

    /**
     * @deprecated Use {@link CatalogService#getUomListAll()} instead.
     */
    @Deprecated
    public final List<UomInfo> getUomListAll() {
        return getCatalogService().getUomListAll();
    }

    /**
     *
     * @return
     * @deprecated Use {@link DataLogicCustomers#getCustomerInsert()} instead.
     */
    @Deprecated
    public final SentenceExec getCustomerInsert() {
        return getDataLogicCustomers().getCustomerInsert();
    }

    /**
     *
     * @return
     * @deprecated Use {@link DataLogicCustomers#getCustomerUpdate()} instead.
     */
    @Deprecated
    public final SentenceExec getCustomerUpdate() {
        return getDataLogicCustomers().getCustomerUpdate();
    }

    /**
     * @deprecated Use {@link DataLogicCustomers#getCustomerDelete()} instead.
     */
    @Deprecated
    public final SentenceExec getCustomerDelete() {
        return getDataLogicCustomers().getCustomerDelete();
    }

    /**
     * @deprecated Use {@link DataLogicAudit#recordLineRemoved(RecordAuditLineRemovedCommand)} instead.
     */
    @Deprecated
    public final void addTicketLineRemoved(String username, String ticketId, String productId, String productName, double quantity) {
        getDataLogicAudit().recordLineRemoved(RecordAuditLineRemovedCommand.of(username, ticketId, productId, productName, quantity));
    }

    /**
     * @deprecated Use {@link DataLogicAudit#recordTicketDeleted(RecordAuditTicketDeletedCommand)} instead.
     */
    @Deprecated
    public final void addTicketDeleted(String username) {
        getDataLogicAudit().recordTicketDeleted(RecordAuditTicketDeletedCommand.of(username));
    }

}
