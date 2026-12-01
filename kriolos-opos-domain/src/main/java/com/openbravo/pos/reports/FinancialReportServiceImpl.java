package com.openbravo.pos.reports;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Implementation of FinancialReportService.
 */
public class FinancialReportServiceImpl implements FinancialReportService {

    private final Session session;

    public FinancialReportServiceImpl(Session session) {
        this.session = session;
    }

    @Override
    public FinancialReport getFinancialReport(String money, Date dateStart, Date dateEnd) throws BasicException {
        FinancialReport report = new FinancialReport();
        report.setDateStart(dateStart);
        report.setDateEnd(dateEnd);

        // 1. Payments (Count, SUM)
        Object[] valtickets = (Object[]) new PreparedSentence(session,
                "SELECT COUNT(*) AS total_count, COALESCE(SUM(payments.TOTAL), 0) AS total_sum "
                        + "FROM payments, receipts "
                        + "WHERE payments.RECEIPT = receipts.ID AND receipts.MONEY = ?",
                SerializerWriteString.INSTANCE,
                new SerializerReadBasic(new Datas[] { Datas.INT, Datas.DOUBLE }))
                .find(money);

        //check columns
        if (valtickets != null && valtickets.length == 2) {
            report.setPaymentCount((Integer) valtickets[0]);
            report.setPaymentTotal((Double) valtickets[1]);
        } else {
            
            report.setPaymentCount(0);
            report.setPaymentTotal(0.0);
        }

        // 2. Payment Lines
        List<PaymentsListLine> paymentLines = new PreparedSentence(session,
                "SELECT payments.PAYMENT, SUM(payments.TOTAL), payments.NOTES, COUNT(payments.PAYMENT) "
                        + "FROM payments, receipts "
                        + "WHERE payments.RECEIPT = receipts.ID AND receipts.MONEY = ? "
                        + "GROUP BY payments.PAYMENT, payments.NOTES",
                SerializerWriteString.INSTANCE,
                new SerializerReadClass(PaymentsListLine.class))
                .list(money);

        report.setPaymentLines(paymentLines != null ? paymentLines : new ArrayList<>());

        // 3. Category Sales Summary (immutable ticketlines snapshot with legacy fallback)
        Object[] valcategorysales = (Object[]) new PreparedSentence(session,
                "SELECT COUNT(*), "
                        + "SUM(tl.UNITS), "
                        + "SUM(COALESCE(tl.LINE_TOTAL, (tl.PRICE + tl.PRICE * COALESCE(tl.TAX_RATE, tx.RATE)) * tl.UNITS)) "
                        + "FROM ticketlines tl "
                        + "INNER JOIN tickets tk ON tl.TICKET = tk.ID "
                        + "LEFT OUTER JOIN receipts r ON tk.ID = r.ID "
                        + "LEFT OUTER JOIN taxes tx ON tl.TAXID = tx.ID "
                        + "WHERE tl.PRODUCT IS NOT NULL "
                        + "AND COALESCE(tk.MONEY, r.MONEY) = ? "
                        + "GROUP BY COALESCE(tk.MONEY, r.MONEY)",
                SerializerWriteString.INSTANCE,
                new SerializerReadBasic(new Datas[] { Datas.INT, Datas.DOUBLE, Datas.DOUBLE }))
                .find(money);

        //check columns
        if (valcategorysales != null && valcategorysales.length == 3) {
            report.setCategorySalesRows((Integer) valcategorysales[0]);
            report.setCategorySalesTotalUnits((Double) valcategorysales[1]);
            report.setCategorySalesTotal((Double) valcategorysales[2]);
        } else {
            report.setCategorySalesRows(0);
            report.setCategorySalesTotalUnits(0.0);
            report.setCategorySalesTotal(0.0);
        }

        // 4. Category Sales Lines (immutable ticketlines snapshot with legacy fallback)
        List<CategorySalesLine> categorys = new PreparedSentence(session,
                "SELECT COALESCE(tl.PRODUCT_CATEGORY_NAME, cat.NAME), "
                        + "SUM(tl.UNITS), "
                        + "SUM(COALESCE(tl.LINE_TOTAL, tl.UNITS * (tl.PRICE + (tl.PRICE * COALESCE(tl.TAX_RATE, tx.RATE))))) "
                        + "FROM ticketlines tl "
                        + "INNER JOIN tickets tk ON tl.TICKET = tk.ID "
                        + "LEFT OUTER JOIN receipts r ON tk.ID = r.ID "
                        + "LEFT OUTER JOIN products p ON tl.PRODUCT = p.ID "
                        + "LEFT OUTER JOIN categories cat ON p.CATEGORY = cat.ID "
                        + "LEFT OUTER JOIN taxes tx ON tl.TAXID = tx.ID "
                        + "WHERE COALESCE(tk.MONEY, r.MONEY) = ? "
                        + "AND COALESCE(tl.PRODUCT_CATEGORY_NAME, cat.NAME) IS NOT NULL "
                        + "GROUP BY COALESCE(tl.PRODUCT_CATEGORY_NAME, cat.NAME)",
                SerializerWriteString.INSTANCE,
                new SerializerReadClass(CategorySalesLine.class))
                .list(money);

        report.setCategorySalesLines(categorys != null ? categorys : new ArrayList<>());

        // 5. Sales Summary
        Object[] recsales = (Object[]) new PreparedSentence(session,
                "SELECT COUNT(DISTINCT receipts.ID), COALESCE(SUM(ticketlines.UNITS * ticketlines.PRICE), 0) "
                        + "FROM receipts, ticketlines "
                        + "WHERE receipts.ID = ticketlines.TICKET AND receipts.MONEY = ?",
                SerializerWriteString.INSTANCE,
                new SerializerReadBasic(new Datas[] { Datas.INT, Datas.DOUBLE }))
                .find(money);

        //check columns
        if (recsales != null && recsales.length == 2) {
            report.setSalesCount((Integer) recsales[0]);
            report.setSalesBase((Double) recsales[1]);
        } else {
            report.setSalesCount(0);
            report.setSalesBase(0.0);
        }

        // 6. Taxes Summary (immutable tickettaxes)
        Object[] rectaxes = (Object[]) new PreparedSentence(session,
                "SELECT COALESCE(SUM(tt.AMOUNT), 0), COALESCE(SUM(tt.BASE), 0) "
                        + "FROM tickettaxes tt "
                        + "INNER JOIN tickets tk ON tt.TICKET = tk.ID "
                        + "LEFT OUTER JOIN receipts r ON tk.ID = r.ID "
                        + "WHERE COALESCE(tk.MONEY, r.MONEY) = ?",
                SerializerWriteString.INSTANCE,
                new SerializerReadBasic(new Datas[] { Datas.DOUBLE, Datas.DOUBLE }))
                .find(money);

        //check columns
        if (rectaxes != null && rectaxes.length == 2) {
            report.setSalesTaxes((Double) rectaxes[0]);
        } else {
            report.setSalesTaxes(0.0);
        }

        // 7. Sales Lines (Taxes breakdown from immutable tickettaxes)
        List<SalesLine> asales = new PreparedSentence(session,
                "SELECT COALESCE(tt.TAX_CATEGORY_NAME, tt.TAX_NAME), "
                        + "COALESCE(SUM(tt.AMOUNT), 0), "
                        + "COALESCE(SUM(tt.BASE), 0), "
                        + "COALESCE(SUM(tt.TOTAL), 0) "
                        + "FROM tickettaxes tt "
                        + "INNER JOIN tickets tk ON tt.TICKET = tk.ID "
                        + "LEFT OUTER JOIN receipts r ON tk.ID = r.ID "
                        + "WHERE COALESCE(tk.MONEY, r.MONEY) = ? "
                        + "GROUP BY COALESCE(tt.TAX_CATEGORY_NAME, tt.TAX_NAME)",
                SerializerWriteString.INSTANCE,
                new SerializerReadClass(SalesLine.class))
                .list(money);

        report.setSalesLines(asales != null ? asales : new ArrayList<>());

        // 8. Removed Lines
        List<RemovedProductLines> removedLines = new PreparedSentence(session,
                "SELECT lineremoved.NAME, lineremoved.TICKETID, lineremoved.PRODUCTNAME, COALESCE(SUM(lineremoved.UNITS),0) AS TOTAL_UNITS  "
                        + "FROM lineremoved "
                        + "WHERE lineremoved.REMOVEDDATE > ? "
                        + "GROUP BY lineremoved.NAME, lineremoved.TICKETID, lineremoved.PRODUCTNAME",
                SerializerWriteDate.INSTANCE,
                new SerializerReadClass(RemovedProductLines.class))
                .list(dateStart);

        report.setRemovedProductLines(removedLines != null ? removedLines : new ArrayList<>());

        // 9. Drawer Opened Lines
        List<DrawerOpenedLines> drawerOpenedLines = new PreparedSentence(session,
                "SELECT OPENDATE, NAME, TICKETID  "
                        + "FROM draweropened "
                        + "WHERE TICKETID = 'No Sale' AND OPENDATE > ? "
                        + "GROUP BY NAME, OPENDATE, TICKETID",
                SerializerWriteDate.INSTANCE,
                new SerializerReadClass(DrawerOpenedLines.class))
                .list(dateStart);

        report.setDrawerOpenedLines(drawerOpenedLines != null ? drawerOpenedLines : new ArrayList<>());

        // 10. Product Sales Summary (immutable ticketlines snapshot with legacy fallback)
        Object[] valproductsales = (Object[]) new PreparedSentence(session,
                "SELECT COUNT(*), SUM(tl.UNITS), "
                        + "SUM(COALESCE(tl.LINE_TOTAL, (tl.PRICE + tl.PRICE * COALESCE(tl.TAX_RATE, tx.RATE)) * tl.UNITS)) "
                        + "FROM ticketlines tl "
                        + "INNER JOIN tickets tk ON tl.TICKET = tk.ID "
                        + "LEFT OUTER JOIN receipts r ON tk.ID = r.ID "
                        + "LEFT OUTER JOIN taxes tx ON tl.TAXID = tx.ID "
                        + "WHERE tl.PRODUCT IS NOT NULL "
                        + "AND COALESCE(tk.MONEY, r.MONEY) = ? "
                        + "GROUP BY COALESCE(tk.MONEY, r.MONEY)",
                SerializerWriteString.INSTANCE,
                new SerializerReadBasic(new Datas[] { Datas.INT, Datas.DOUBLE, Datas.DOUBLE }))
                .find(money);

        //check columns
        if (valproductsales != null && valproductsales.length == 3) {
            report.setProductSalesRows((Integer) valproductsales[0]);
            report.setProductSalesTotalUnits((Double) valproductsales[1]);
            report.setProductSalesTotal((Double) valproductsales[2]);
        } else {
            report.setProductSalesRows(0);
            report.setProductSalesTotalUnits(0.0);
            report.setProductSalesTotal(0.0);
        }

        // 11. Product Sales Lines (immutable ticketlines snapshot with legacy fallback)
        List<ProductSalesLine> products = new PreparedSentence(session,
                "SELECT COALESCE(tl.PRODUCT_NAME, p.NAME), "
                        + "SUM(tl.UNITS), "
                        + "tl.PRICE, "
                        + "COALESCE(tl.TAX_RATE, tx.RATE) "
                        + "FROM ticketlines tl "
                        + "INNER JOIN tickets tk ON tl.TICKET = tk.ID "
                        + "LEFT OUTER JOIN receipts r ON tk.ID = r.ID "
                        + "LEFT OUTER JOIN products p ON tl.PRODUCT = p.ID "
                        + "LEFT OUTER JOIN taxes tx ON tl.TAXID = tx.ID "
                        + "WHERE COALESCE(tk.MONEY, r.MONEY) = ? "
                        + "AND COALESCE(tl.PRODUCT_NAME, p.NAME) IS NOT NULL "
                        + "GROUP BY COALESCE(tl.PRODUCT_NAME, p.NAME), tl.PRICE, COALESCE(tl.TAX_RATE, tx.RATE)",
                SerializerWriteString.INSTANCE,
                new SerializerReadClass(ProductSalesLine.class))
                .list(money);

        report.setProductSalesLines(products != null ? products : new ArrayList<>());

        return report;
    }
}
