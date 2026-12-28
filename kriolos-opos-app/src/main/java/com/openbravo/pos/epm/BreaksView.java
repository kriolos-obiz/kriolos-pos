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

package com.openbravo.pos.epm;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.pos.panels.AppView;
import com.openbravo.ui.data.binding.SwingBinder;
import java.awt.Component;
import java.awt.Font;
import java.util.List;
import java.util.UUID;
import javax.swing.GroupLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.LayoutStyle;

/**
 * Strongly typed editor panel for employee break configurations, supporting
 * two-way Swing data binding, headless testing, and real-time validation.
 *
 * @author Ali Safdar and Aneeqa Baber
 * @author KriolOS
 */
public final class BreaksView extends javax.swing.JPanel implements EditorRecord<BreaksInfo> {

    private static final long serialVersionUID = 1L;

    private String m_oId;
    private final ShiftService shiftService;
    private DirtyManager m_Dirty;
    private SwingBinder<BreaksInfo> binder;

    /**
     * Headless constructor for testing without AppView.
     *
     * @param dirty DirtyManager listener
     */
    public BreaksView(DirtyManager dirty) {
        this(null, dirty, null);
    }

    /**
     * Creates new form BreaksView
     *
     * @param app
     * @param dirty
     */
    public BreaksView(AppView app, DirtyManager dirty) {
        this(app, dirty, null);
    }

    public BreaksView(AppView app, DirtyManager dirty, ShiftService shiftService) {
        this.shiftService = shiftService != null ? shiftService : (app != null ? app.getBean(ShiftService.class) : null);
        initComponents();
        this.m_Dirty = dirty;
        if (dirty != null) {
            m_jBreakName.getDocument().addDocumentListener(dirty);
            m_jVisible.addActionListener(dirty);
            m_jBreakDescription.getDocument().addDocumentListener(dirty);
        }
        initValidator();
        writeValueEOF();
    }

    private void initValidator() {
        binder = new SwingBinder<>(new BreaksInfo());

        binder.forField(m_jBreakName)
                .asRequired(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.name")))
                .bind(BreaksInfo::getName, BreaksInfo::setName);

        binder.forField(m_jBreakDescription)
                .bind(b -> b != null && b.getNotes() != null ? b.getNotes() : "", BreaksInfo::setNotes);

        binder.forField(m_jVisible)
                .bind(BreaksInfo::isVisible, BreaksInfo::setVisible);

        binder.addStatusChangeListener(() -> {
            if (m_Dirty != null) {
                m_Dirty.setDirty(true);
            }
        });
    }

    public boolean isFormValid() {
        return binder == null || binder.validate();
    }

    public boolean isDataValid() {
        return isFormValid();
    }

    JTextField getBreakNameField() {
        return m_jBreakName;
    }

    JTextArea getBreakDescriptionArea() {
        return m_jBreakDescription;
    }

    JCheckBox getVisibleCheckBox() {
        return m_jVisible;
    }

    void activate() throws BasicException {
        if (shiftService != null) {
            List<BreaksInfo> a = shiftService.getBreaksListAll();
            a.add(0, null);
        }
    }

    /**
     *
     */
    @Override
    public void writeValueEOF() {
        if (binder != null) {
            binder.clear();
        }
        m_oId = null;
        m_jBreakName.setText(null);
        m_jBreakDescription.setText(null);
        m_jVisible.setSelected(false);
        m_jBreakName.setEditable(false);
        m_jBreakDescription.setEnabled(false);
        m_jVisible.setEnabled(false);
    }

    /**
     *
     */
    @Override
    public void writeValueInsert() {
        if (binder != null) {
            binder.clear();
        }
        m_oId = null;
        m_jBreakName.setText(null);
        m_jBreakDescription.setText(null);
        m_jVisible.setSelected(true);
        m_jBreakName.setEditable(true);
        m_jBreakDescription.setEnabled(true);
        m_jVisible.setEnabled(true);
    }

    /**
     *
     * @param breaks
     */
    @Override
    public void writeValueEdit(BreaksInfo breaks) {
        if (breaks == null) {
            writeValueEOF();
            return;
        }
        m_oId = breaks.getId();
        m_jBreakName.setText(breaks.getName());
        m_jBreakDescription.setText(breaks.getNotes());
        m_jVisible.setSelected(breaks.isVisible());
        m_jBreakName.setEditable(true);
        m_jBreakDescription.setEnabled(true);
        m_jVisible.setEnabled(true);
        if (binder != null) {
            binder.readBean(breaks);
        }
    }

    /**
     *
     * @param breaks
     */
    @Override
    public void writeValueDelete(BreaksInfo breaks) {
        if (breaks == null) {
            writeValueEOF();
            return;
        }
        m_oId = breaks.getId();
        m_jBreakName.setText(breaks.getName());
        m_jBreakDescription.setText(breaks.getNotes());
        m_jVisible.setSelected(breaks.isVisible());
        m_jBreakName.setEditable(false);
        m_jBreakDescription.setEnabled(false);
        m_jVisible.setEnabled(false);
        if (binder != null) {
            binder.readBean(breaks);
        }
    }

    /**
     *
     */
    @Override
    public void refresh() {
    }

    /**
     *
     * @return
     */
    @Override
    public Component getComponent() {
        return this;
    }

    /**
     *
     * @return
     * @throws BasicException
     */
    @Override
    public BreaksInfo createValue() throws BasicException {
        BreaksInfo info = new BreaksInfo(
            m_oId == null ? UUID.randomUUID().toString() : m_oId,
            m_jBreakName.getText(),
            m_jBreakDescription.getText(),
            m_jVisible.isSelected()
        );
        if (binder != null) {
            try {
                binder.writeBean(info);
            } catch (SwingBinder.ValidationException ex) {
                java.util.logging.Logger.getLogger(BreaksView.class.getName()).log(java.util.logging.Level.FINE, "Ignored exception", ex);
                // validation state is surfaced by binder.validate() / isFormValid()
            }
        }
        return info;
    }
    
    private JLabel jLabel1;
    private JScrollPane jScrollPane1;
    private JLabel m_Name3;
    private JLabel m_Ncx;
    private JTextArea m_jBreakDescription;
    private JTextField m_jBreakName;
    private JCheckBox m_jVisible;

    private void initComponents() {
        m_jBreakName = new JTextField();
        jScrollPane1 = new JScrollPane();
        m_jBreakDescription = new JTextArea();
        m_jVisible = new JCheckBox();
        m_Ncx = new JLabel();
        m_Name3 = new JLabel();
        jLabel1 = new JLabel();

        setName("kriolos:epm:breaks-view");

        m_jBreakName.setName("kriolos:epm:breaks-name");
        m_jBreakName.setFont(new Font("Arial", Font.PLAIN, 12));

        m_jBreakDescription.setName("kriolos:epm:breaks-description");
        m_jBreakDescription.setColumns(20);
        m_jBreakDescription.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jBreakDescription.setLineWrap(true);
        m_jBreakDescription.setRows(5);
        jScrollPane1.setViewportView(m_jBreakDescription);

        m_jVisible.setName("kriolos:epm:breaks-visible");
        m_jVisible.setFont(new Font("Arial", Font.PLAIN, 12));

        m_Ncx.setFont(new Font("Arial", Font.PLAIN, 12));
        m_Ncx.setText(AppLocal.getIntString("label.epm.visible"));

        m_Name3.setFont(new Font("Arial", Font.PLAIN, 12));
        m_Name3.setText(AppLocal.getIntString("label.epm.notes"));

        jLabel1.setFont(new Font("Arial", Font.PLAIN, 12));
        jLabel1.setText(AppLocal.getIntString("label.epm.employee"));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                        .addComponent(jLabel1, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE)
                                        .addComponent(m_Name3, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE)
                                        .addComponent(m_Ncx, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                        .addComponent(m_jVisible)
                                        .addComponent(m_jBreakName)
                                        .addComponent(jScrollPane1, GroupLayout.PREFERRED_SIZE, 223, GroupLayout.PREFERRED_SIZE))
                                .addGap(214, 214, 214))
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(m_jBreakName, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(m_Ncx, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(m_Name3, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(m_jVisible, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(jScrollPane1, GroupLayout.PREFERRED_SIZE, 138, GroupLayout.PREFERRED_SIZE)))
                                .addContainerGap(35, Short.MAX_VALUE))
        );
    }
}
