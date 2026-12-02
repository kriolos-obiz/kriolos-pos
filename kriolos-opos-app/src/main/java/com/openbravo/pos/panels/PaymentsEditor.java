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

package com.openbravo.pos.panels;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.loader.IKeyed;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.editor.JEditorCurrency;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;
import com.openbravo.pos.payment.PaymentMovement;
import com.openbravo.ui.data.binding.SwingBinder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Date;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.LayoutStyle;

/**
 * Strongly typed editor panel for cash drawer movements (Cash In / Cash Out),
 * supporting two-way Swing data binding and real-time validation.
 *
 * @author adrianromero
 * @author KriolOS
 */
public final class PaymentsEditor extends javax.swing.JPanel implements EditorRecord<PaymentMovement> {

    private static final long serialVersionUID = 1L;
    private static final System.Logger LOGGER = System.getLogger(PaymentsEditor.class.getName());

    private final ComboBoxValModel m_ReasonModel;

    private String m_sId;
    private String m_sPaymentId;
    private Date datenew;

    private final AppView m_App;
    private String m_sNotes;
    private DirtyManager dirty;
    private SwingBinder<PaymentModel> binder;

    /**
     * Mutable model adapting the immutable PaymentMovement domain record for data binding.
     */
    public static final class PaymentModel {
        private String reason;
        private Double total;
        private String notes;

        public PaymentModel() {
            this("cashin", null, "");
        }

        public PaymentModel(String reason, Double total, String notes) {
            this.reason = reason;
            this.total = total;
            this.notes = notes;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }

        public Double getTotal() {
            return total;
        }

        public void setTotal(Double total) {
            this.total = total;
        }

        public String getNotes() {
            return notes;
        }

        public void setNotes(String notes) {
            this.notes = notes;
        }
    }

    /**
     * Creates new form PaymentsEditor without AppView for headless testing.
     *
     * @param dirty DirtyManager listener
     */
    public PaymentsEditor(DirtyManager dirty) {
        this(null, dirty);
    }

    /**
     * Creates new form PaymentsEditor
     *
     * @param oApp  active AppView
     * @param dirty DirtyManager listener
     */
    public PaymentsEditor(AppView oApp, DirtyManager dirty) {
        this.m_App = oApp;
        this.dirty = dirty;

        initComponents();

        m_ReasonModel = new ComboBoxValModel();
        m_ReasonModel.add(new PaymentReasonPositive("cashin", AppLocal.getIntString("transpayment.cashin")));
        m_ReasonModel.add(new PaymentReasonNegative("cashout", AppLocal.getIntString("transpayment.cashout")));
        m_jreason.setModel(m_ReasonModel);

        jTotal.addEditorKeys(m_jKeys);

        if (dirty != null) {
            m_jreason.addActionListener(dirty);
            jTotal.addPropertyChangeListener("Text", dirty);
            m_jNotes.addPropertyChangeListener("Text", dirty);
        }
        m_jNotes.addEditorKeys(m_jKeys);

        initValidator();
        writeValueEOF();
    }

    private void initValidator() {
        binder = new SwingBinder<>(new PaymentModel());

        @SuppressWarnings("unchecked")
        JComboBox<Object> reasonCombo = (JComboBox<Object>) m_jreason;
        binder.forField(reasonCombo)
                .bind(
                        model -> {
                            Object selected = m_ReasonModel.getSelectedItem();
                            return selected instanceof PaymentReason pr ? pr : null;
                        },
                        (model, selected) -> {
                            if (selected instanceof PaymentReason pr) {
                                model.setReason(pr.getKey());
                            } else if (selected != null) {
                                model.setReason(selected.toString());
                            }
                        }
                );

        binder.addStatusChangeListener(() -> {
            if (dirty != null) {
                dirty.setDirty(true);
            }
        });
    }

    public boolean isFormValid() {
        Double val = jTotal != null ? jTotal.getValue() : null;
        boolean totalValid = val != null && Math.abs(val) > 0.0001;
        if (!totalValid && jTotal != null) {
            jTotal.setBorder(BorderFactory.createLineBorder(Color.RED, 1));
            jTotal.setToolTipText(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.paymenttotal")));
        } else if (jTotal != null) {
            jTotal.setBorder(null);
            jTotal.setToolTipText(null);
        }
        boolean binderValid = binder == null || binder.validate();
        return totalValid && binderValid;
    }

    public boolean isDataValid() {
        return isFormValid();
    }

    public SwingBinder<PaymentModel> getBinder() {
        return binder;
    }

    public JEditorCurrency getTotalEditor() {
        return jTotal;
    }

    public JEditorString getNotesEditor() {
        return m_jNotes;
    }

    public JComboBox getReasonComboBox() {
        return m_jreason;
    }

    @Override
    public void writeValueEOF() {
        m_sId = null;
        m_sPaymentId = null;
        datenew = null;
        setReasonTotal(null, null);
        m_jreason.setEnabled(false);
        jTotal.setEnabled(false);
        jTotal.setBorder(null);
        jTotal.setToolTipText(null);
        m_sNotes = null;
        m_jNotes.setText(null);
        m_jNotes.setEnabled(false);
        if (binder != null) {
            binder.clear();
        }
    }

    @Override
    public void writeValueInsert() {
        m_sId = null;
        m_sPaymentId = null;
        datenew = null;
        setReasonTotal("cashin", null);
        m_jreason.setEnabled(true);
        jTotal.setEnabled(true);
        jTotal.setBorder(null);
        jTotal.setToolTipText(null);
        jTotal.activate();
        m_sNotes = null;
        m_jNotes.setEnabled(true);
        m_jNotes.setText(null);
        if (binder != null) {
            binder.clear();
        }
    }

    @Override
    public void writeValueDelete(PaymentMovement payment) {
        if (payment == null) {
            writeValueEOF();
            return;
        }
        m_sId = payment.receiptId();
        datenew = payment.date();
        m_sPaymentId = payment.paymentId();
        setReasonTotal(payment.reason(), payment.total());
        m_jreason.setEnabled(false);
        jTotal.setEnabled(false);
        jTotal.setBorder(null);
        jTotal.setToolTipText(null);
        m_sNotes = payment.notes();
        m_jNotes.setText(m_sNotes);
        m_jNotes.setEnabled(false);
        if (binder != null) {
            binder.readBean(new PaymentModel(payment.reason(), payment.total(), payment.notes()));
        }
    }

    @Override
    public void writeValueEdit(PaymentMovement payment) {
        if (payment == null) {
            writeValueEOF();
            return;
        }
        m_sId = payment.receiptId();
        datenew = payment.date();
        m_sPaymentId = payment.paymentId();
        setReasonTotal(payment.reason(), payment.total());
        m_jreason.setEnabled(false);
        jTotal.setEnabled(false);
        jTotal.setBorder(null);
        jTotal.setToolTipText(null);
        jTotal.activate();
        m_sNotes = payment.notes();
        m_jNotes.setText(m_sNotes);
        m_jNotes.setEnabled(false);
        if (binder != null) {
            binder.readBean(new PaymentModel(payment.reason(), payment.total(), payment.notes()));
        }
    }

    @Override
    public PaymentMovement createValue() throws BasicException {
        String receiptId = m_sId == null ? UUID.randomUUID().toString() : m_sId;
        String activeCashIndex = m_App != null ? m_App.getActiveCashIndex() : "1";
        Date date = datenew == null ? new Date() : datenew;
        String paymentId = m_sPaymentId == null ? UUID.randomUUID().toString() : m_sPaymentId;
        String reasonKey = (String) m_ReasonModel.getSelectedKey();
        PaymentReason reason = (PaymentReason) m_ReasonModel.getSelectedItem();
        Double dtotal = jTotal.getValue();
        double total = 0.0;
        if (dtotal != null) {
            Double signed = reason == null ? dtotal : reason.addSignum(dtotal);
            total = signed != null ? signed : 0.0;
        }
        m_sNotes = m_jNotes.getText();
        String notes = m_sNotes == null ? "" : m_sNotes;

        PaymentModel model = new PaymentModel(
                reasonKey != null ? reasonKey : "cashin",
                dtotal,
                notes
        );
        if (binder != null) {
            try {
                binder.writeBean(model);
            } catch (SwingBinder.ValidationException ex) {
                LOGGER.log(System.Logger.Level.WARNING, "Validation in createValue: " + ex.getMessage());
            }
        }

        return new PaymentMovement(
                receiptId,
                activeCashIndex,
                date,
                paymentId,
                model.getReason() != null ? model.getReason() : (reasonKey != null ? reasonKey : "cashin"),
                total,
                notes
        );
    }

    @Override
    public Component getComponent() {
        return this;
    }

    @Override
    public void refresh() {
    }

    private void setReasonTotal(String reasonfield, Double totalfield) {
        m_ReasonModel.setSelectedKey(reasonfield);
        PaymentReason reason = (PaymentReason) m_ReasonModel.getSelectedItem();
        if (totalfield == null) {
            jTotal.setDoubleValue(null);
        } else if (reason == null) {
            jTotal.setDoubleValue(totalfield);
        } else {
            jTotal.setDoubleValue(reason.positivize(totalfield));
        }
    }

    private static abstract class PaymentReason implements IKeyed<String> {
        private String m_sKey;
        private String m_sText;

        public PaymentReason(String key, String text) {
            m_sKey = key;
            m_sText = text;
        }

        @Override
        public String getKey() {
            return m_sKey;
        }
        public abstract Double positivize(Double d);
        public abstract Double addSignum(Double d);

        @Override
        public String toString() {
            return m_sText;
        }
    }

    private static class PaymentReasonPositive extends PaymentReason {
        public PaymentReasonPositive(String key, String text) {
            super(key, text);
        }
        @Override
        public Double positivize(Double d) {
            return d;
        }
        @Override
        public Double addSignum(Double value) {
            if (value == null) {
                return null;
            } else if (value < 0.0) {
                return -value;
            } else {
                return value;
            }
        }
    }

    private static class PaymentReasonNegative extends PaymentReason {
        public PaymentReasonNegative(String key, String text) {
            super(key, text);
        }
        @Override
        public Double positivize(Double d) {
            return d == null ? null : -d;
        }
        @Override
        public Double addSignum(Double d) {
            if (d == null) {
                return null;
            } else if (d > 0.0) {
                return -d;
            } else {
                return d;
            }
        }
    }

    /**
     * This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    private JLabel jLabel3;
    private JLabel jLabel5;
    private JPanel jPanel2;
    private JPanel jPanel3;
    private JEditorCurrency jTotal;
    private JEditorKeys m_jKeys;
    private JEditorString m_jNotes;
    private JComboBox<Object> m_jreason;

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    private void initComponents() {
        jPanel3 = new JPanel();
        jLabel5 = new JLabel();
        m_jreason = new JComboBox<>();
        jLabel3 = new JLabel();
        jTotal = new JEditorCurrency();
        m_jNotes = new JEditorString();
        jPanel2 = new JPanel();
        m_jKeys = new JEditorKeys();

        setName("kriolos:panels:payments-editor");
        setLayout(new BorderLayout());

        jPanel3.setMaximumSize(new Dimension(362, 208));

        jLabel5.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel5.setText(AppLocal.getIntString("label.paymentreason"));
        jLabel5.setPreferredSize(new Dimension(110, 30));

        m_jreason.setName("kriolos:panels:payments-reason");
        m_jreason.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jreason.setFocusable(false);
        m_jreason.setPreferredSize(new Dimension(200, 30));

        jLabel3.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel3.setText(AppLocal.getIntString("label.paymenttotal"));
        jLabel3.setPreferredSize(new Dimension(110, 30));

        jTotal.setName("kriolos:panels:payments-total");
        jTotal.setFont(new Font("Arial", Font.PLAIN, 14));
        jTotal.setPreferredSize(new Dimension(200, 30));

        m_jNotes.setName("kriolos:panels:payments-notes");
        m_jNotes.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jNotes.setPreferredSize(new Dimension(132, 100));

        GroupLayout jPanel3Layout = new GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
                jPanel3Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel3Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel3Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel3Layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                        .addComponent(m_jNotes, GroupLayout.DEFAULT_SIZE, 234, Short.MAX_VALUE)
                                        .addComponent(m_jreason, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jTotal, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                .addContainerGap())
        );
        jPanel3Layout.setVerticalGroup(
                jPanel3Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel3Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel3Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jreason, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(jPanel3Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                        .addComponent(jTotal, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addComponent(m_jNotes, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addContainerGap())
        );

        add(jPanel3, BorderLayout.CENTER);

        jPanel2.setLayout(new BorderLayout());

        m_jKeys.setName("kriolos:panels:payments-keys");
        jPanel2.add(m_jKeys, BorderLayout.NORTH);

        add(jPanel2, BorderLayout.LINE_END);
    }

}
