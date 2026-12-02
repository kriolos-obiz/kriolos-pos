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
import com.openbravo.beans.JCalendarPanel2;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.format.Formats;
import com.openbravo.pos.panels.AppView;
import com.openbravo.ui.data.binding.SwingBinder;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Calendar;
import java.util.Date;
import java.util.UUID;
import javax.swing.GroupLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.LayoutStyle;

/**
 * Strongly typed editor panel for employee leave records, supporting
 * two-way Swing data binding, headless testing, and real-time validation.
 *
 * @author Ali Safdar and Aneeqa Baber
 * @author KriolOS
 */
public final class LeavesView extends javax.swing.JPanel implements EditorRecord<LeavesInfo> {

    private static final long serialVersionUID = 1L;

    private String leaveId;
    private String m_employeeid;
    private Date beginDate;
    private Date endDate;

    private DirtyManager m_Dirty;
    private ShiftService shiftService;
    private SwingBinder<LeavesInfo> binder;

    /**
     * Headless constructor for testing without AppView.
     *
     * @param dirty DirtyManager listener
     */
    public LeavesView(DirtyManager dirty) {
        this(null, dirty, null);
    }

    /**
     * Creates new form LeavesView
     *
     * @param app
     * @param dirty
     */
    public LeavesView(AppView app, DirtyManager dirty) {
        this(app, dirty, null);
    }

    public LeavesView(AppView app, DirtyManager dirty, ShiftService shiftService) {
        this.shiftService = shiftService != null ? shiftService : (app != null ? app.getBean(ShiftService.class) : null);
        initComponents();

        this.m_Dirty = dirty;
        if (dirty != null) {
            m_jEmployeeName.getDocument().addDocumentListener(dirty);
            m_jStartDate.getDocument().addDocumentListener(dirty);
            m_jEndDate.getDocument().addDocumentListener(dirty);
            m_jLeaveNote.getDocument().addDocumentListener(dirty);
        }
        initValidator();
        writeValueEOF();
    }

    @Deprecated
    public DataLogicPresenceManagement getDataLogicPresenceManagement() {
        return shiftService instanceof DataLogicPresenceManagement dl ? dl : null;
    }

    private void initValidator() {
        binder = new SwingBinder<>(new LeavesInfo());

        binder.forField(m_jEmployeeName)
                .asRequired(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.epm.employee")))
                .bind(LeavesInfo::getName, LeavesInfo::setName);

        binder.forField(m_jStartDate)
                .bind(
                        l -> l != null && l.getStartDate() != null ? Formats.TIMESTAMP.formatValue(l.getStartDate()) : "",
                        (l, s) -> l.setStartDate(s)
                );

        binder.forField(m_jEndDate)
                .bind(
                        l -> l != null && l.getEndDate() != null ? Formats.TIMESTAMP.formatValue(l.getEndDate()) : "",
                        (l, s) -> l.setEndDate(s)
                );

        binder.forField(m_jLeaveNote)
                .bind(
                        l -> l != null && l.getNotes() != null ? l.getNotes() : "",
                        LeavesInfo::setNotes
                );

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

    javax.swing.JTextField getEmployeeNameField() {
        return m_jEmployeeName;
    }

    javax.swing.JTextField getStartDateField() {
        return m_jStartDate;
    }

    javax.swing.JTextField getEndDateField() {
        return m_jEndDate;
    }

    javax.swing.JTextArea getLeaveNoteArea() {
        return m_jLeaveNote;
    }

    javax.swing.JButton getBtnEmployee() {
        return btnEmployee;
    }

    void activate() throws BasicException {
    }

    /**
     *
     */
    @Override
    public void writeValueEOF() {
        if (binder != null) {
            binder.clear();
        }
        leaveId = null;
        m_employeeid = null;
        m_jEmployeeName.setText(null);
        m_jStartDate.setText(null);
        m_jEndDate.setText(null);
        m_jLeaveNote.setText(null);
        m_jEmployeeName.setEditable(false);
        m_jStartDate.setEnabled(false);
        m_jEndDate.setEnabled(false);
        m_jLeaveNote.setEnabled(false);
    }

    /**
     *
     */
    @Override
    public void writeValueInsert() {
        if (binder != null) {
            binder.clear();
        }
        leaveId = null;
        m_employeeid = null;
        m_jEmployeeName.setText(null);
        m_jStartDate.setText(null);
        m_jEndDate.setText(null);
        m_jLeaveNote.setText(null);
        m_jEmployeeName.setEditable(true);
        m_jStartDate.setEnabled(true);
        m_jEndDate.setEnabled(true);
        m_jLeaveNote.setEnabled(true);
    }

    /**
     *
     * @param leaves
     */
    @Override
    public void writeValueEdit(LeavesInfo leaves) {
        if (leaves == null) {
            writeValueEOF();
            return;
        }
        leaveId = leaves.getID();
        m_employeeid = leaves.getPplId();
        m_jEmployeeName.setText(leaves.getName());
        m_jStartDate.setText(leaves.getStartDate() != null ? Formats.TIMESTAMP.formatValue(leaves.getStartDate()) : null);
        m_jEndDate.setText(leaves.getEndDate() != null ? Formats.TIMESTAMP.formatValue(leaves.getEndDate()) : null);
        m_jLeaveNote.setText(leaves.getNotes());
        m_jEmployeeName.setEditable(true);
        m_jStartDate.setEnabled(true);
        m_jEndDate.setEnabled(true);
        m_jLeaveNote.setEnabled(true);
        if (binder != null) {
            binder.readBean(leaves);
        }
    }

    /**
     *
     * @param leaves
     */
    @Override
    public void writeValueDelete(LeavesInfo leaves) {
        if (leaves == null) {
            writeValueEOF();
            return;
        }
        leaveId = leaves.getID();
        m_employeeid = leaves.getPplId();
        m_jEmployeeName.setText(leaves.getName());
        m_jStartDate.setText(leaves.getStartDate() != null ? Formats.TIMESTAMP.formatValue(leaves.getStartDate()) : null);
        m_jEndDate.setText(leaves.getEndDate() != null ? Formats.TIMESTAMP.formatValue(leaves.getEndDate()) : null);
        m_jLeaveNote.setText(leaves.getNotes());
        m_jEmployeeName.setEditable(false);
        m_jStartDate.setEnabled(false);
        m_jEndDate.setEnabled(false);
        m_jLeaveNote.setEnabled(false);
        if (binder != null) {
            binder.readBean(leaves);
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
     * @return @throws BasicException
     */
    @Override
    public LeavesInfo createValue() throws BasicException {
        String id = leaveId == null ? UUID.randomUUID().toString() : leaveId;
        String name = m_jEmployeeName.getText();
        Date startDate = Formats.TIMESTAMP.parseValue(m_jStartDate.getText());
        Date endDate = Formats.TIMESTAMP.parseValue(m_jEndDate.getText());
        String notes = m_jLeaveNote.getText();

        if (m_employeeid != null && shiftService != null) {
            boolean isCheckedIn = shiftService.isCheckedIn(m_employeeid);
            Date systemDate = new Date();
            if (isCheckedIn && startDate != null && endDate != null && startDate.before(systemDate) && endDate.after(systemDate)) {
                shiftService.blockEmployee(m_employeeid);
            }
        }
        LeavesInfo info = new LeavesInfo(id, m_employeeid, name, startDate, endDate, notes);
        if (binder != null) {
            try {
                binder.writeBean(info);
            } catch (SwingBinder.ValidationException ex) {
                // validation state is surfaced by binder.validate() / isFormValid()
            }
        }
        return info;
    }
// TODO - rewrite IsValidEndDate using Apache commons or Calendar 

    private boolean IsValidEndDate(Date date) {
        Date systemDate = new Date();
        if (!m_jStartDate.getText().equals("")) {
            Date startdate;
            try {
                startdate = Formats.TIMESTAMP.parseValue(m_jStartDate.getText());
                return (startdate.before(date)
                        || isSameDay(systemDate, date));

            } catch (BasicException ex) {
            }
        }
        return (systemDate.before(date)
                || isSameDay(systemDate, date));
    }

// TODO - rewrite IsValidStartDate using Apache commons or Calendar 
    private boolean IsValidStartDate(Date date) {
        Date systemDate = new Date();
        boolean validEndDate = true;
        if (!m_jEndDate.getText().equals("")) {
            try {
                Date enddate = Formats.TIMESTAMP.parseValue(m_jEndDate.getText());
                validEndDate = (enddate.after(date)
                        || isSameDay(systemDate, date));
            } catch (BasicException ex) {
            }
        }
        return validEndDate && (systemDate.before(date)
                || isSameDay(systemDate, date));
    }

    /**
     * Compare two date by Day/Month/Year
     *
     * @param date1
     * @param date2
     * @return true is two date is same day in time
     */
    private boolean isSameDay(Date date1, Date date2) {
        Calendar cal1 = Calendar.getInstance();
        Calendar cal2 = Calendar.getInstance();

        cal1.setTime(date1);
        cal2.setTime(date2);
        return cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
                && cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR);
    }

    private JButton btnEmployee;
    private JButton btnEndDate;
    private JButton btnStartDate;
    private JScrollPane jScrollPane1;
    private JLabel m_EndDate;
    private JLabel m_Name;
    private JLabel m_Notes;
    private JLabel m_StartDate;
    private JTextField m_jEmployeeName;
    private JTextField m_jEndDate;
    private JTextArea m_jLeaveNote;
    private JTextField m_jStartDate;

    public JButton getBtnStartDate() {
        return btnStartDate;
    }

    public JButton getBtnEndDate() {
        return btnEndDate;
    }

    private void initComponents() {
        m_jEmployeeName = new JTextField();
        jScrollPane1 = new JScrollPane();
        m_jLeaveNote = new JTextArea();
        m_Name = new JLabel();
        m_StartDate = new JLabel();
        m_EndDate = new JLabel();
        m_jStartDate = new JTextField();
        m_Notes = new JLabel();
        btnEmployee = new JButton();
        btnEndDate = new JButton();
        btnStartDate = new JButton();
        m_jEndDate = new JTextField();

        setName("kriolos:epm:leaves-view");

        m_jEmployeeName.setName("kriolos:epm:leaves-employee-name");
        m_jEmployeeName.setEditable(false);
        m_jEmployeeName.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jEmployeeName.setPreferredSize(new Dimension(0, 30));

        m_jLeaveNote.setName("kriolos:epm:leaves-note");
        m_jLeaveNote.setColumns(20);
        m_jLeaveNote.setFont(new Font("Monospaced", Font.PLAIN, 14));
        m_jLeaveNote.setLineWrap(true);
        m_jLeaveNote.setRows(5);
        jScrollPane1.setViewportView(m_jLeaveNote);

        m_Name.setFont(new Font("Arial", Font.PLAIN, 12));
        m_Name.setText(AppLocal.getIntString("label.epm.employee"));
        m_Name.setPreferredSize(new Dimension(0, 30));

        m_StartDate.setFont(new Font("Arial", Font.PLAIN, 12));
        m_StartDate.setText(AppLocal.getIntString("label.epm.startdate"));
        m_StartDate.setPreferredSize(new Dimension(0, 30));

        m_EndDate.setFont(new Font("Arial", Font.PLAIN, 12));
        m_EndDate.setText(AppLocal.getIntString("label.epm.enddate"));
        m_EndDate.setPreferredSize(new Dimension(0, 30));

        m_jStartDate.setName("kriolos:epm:leaves-start-date");
        m_jStartDate.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jStartDate.setPreferredSize(new Dimension(0, 30));

        m_Notes.setFont(new Font("Arial", Font.PLAIN, 12));
        m_Notes.setText(AppLocal.getIntString("label.epm.notes"));
        m_Notes.setPreferredSize(new Dimension(0, 30));

        btnEmployee.setName("kriolos:epm:leaves-employee-button");
        btnEmployee.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/user_sml.png")));
        btnEmployee.setFocusPainted(false);
        btnEmployee.setFocusable(false);
        btnEmployee.setMaximumSize(new Dimension(48, 32));
        btnEmployee.setMinimumSize(new Dimension(32, 32));
        btnEmployee.setPreferredSize(new Dimension(48, 32));
        btnEmployee.setRequestFocusEnabled(false);
        btnEmployee.addActionListener(evt -> onSelectEmployee());

        btnEndDate.setName("kriolos:epm:leaves-end-date-button");
        btnEndDate.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/date.png")));
        btnEndDate.setMaximumSize(new Dimension(48, 32));
        btnEndDate.setMinimumSize(new Dimension(32, 32));
        btnEndDate.setPreferredSize(new Dimension(48, 32));
        btnEndDate.addActionListener(evt -> onSelectEndDate());

        btnStartDate.setName("kriolos:epm:leaves-start-date-button");
        btnStartDate.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/date.png")));
        btnStartDate.setPreferredSize(new Dimension(48, 32));
        btnStartDate.addActionListener(evt -> onSelectStartDate());

        m_jEndDate.setName("kriolos:epm:leaves-end-date");
        m_jEndDate.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jEndDate.setPreferredSize(new Dimension(0, 30));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                        .addComponent(m_Notes, GroupLayout.Alignment.TRAILING, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE)
                                        .addComponent(m_EndDate, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE)
                                        .addComponent(m_StartDate, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE)
                                        .addComponent(m_Name, GroupLayout.DEFAULT_SIZE, 126, Short.MAX_VALUE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                        .addGroup(layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                                        .addComponent(m_jEndDate, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(m_jStartDate, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(m_jEmployeeName, GroupLayout.DEFAULT_SIZE, 172, Short.MAX_VALUE))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(btnStartDate, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(btnEmployee, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(btnEndDate, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                                        .addComponent(jScrollPane1, GroupLayout.DEFAULT_SIZE, 258, Short.MAX_VALUE))
                                .addGap(77, 77, 77))
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                .addComponent(m_Name, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jEmployeeName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addComponent(btnEmployee, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                .addComponent(m_StartDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jStartDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addComponent(btnStartDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(btnEndDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                .addComponent(m_EndDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jEndDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(m_Notes, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jScrollPane1, GroupLayout.PREFERRED_SIZE, 141, GroupLayout.PREFERRED_SIZE))
                                .addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
    }

    @SuppressWarnings("deprecation")
    private void onSelectEmployee() {
        JEmployeeFinder finder = JEmployeeFinder.getEmployeeFinder(this, shiftService);
        finder.search(null);
        finder.setVisible(true);

        if (finder.getSelectedEmployee() != null) {
            m_jEmployeeName.setText(finder.getSelectedEmployee().getName());
            m_employeeid = finder.getSelectedEmployee().getId();
        } else {
            m_jEmployeeName.setText(null);
            m_employeeid = null;
        }
    }

    private void onSelectEndDate() {
        Date date;
        try {
            date = Formats.TIMESTAMP.parseValue(m_jEndDate.getText());
        } catch (BasicException e) {
            date = null;
        }
        date = JCalendarPanel2.showCalendarTimeHours(this, date);
        if (date != null) {
            m_jEndDate.setText(Formats.TIMESTAMP.formatValue(date));
        }
    }

    private void onSelectStartDate() {
        Date date;
        try {
            date = Formats.TIMESTAMP.parseValue(m_jStartDate.getText());
        } catch (BasicException e) {
            date = null;
        }
        date = JCalendarPanel2.showCalendarTimeHours(this, date);
        if (date != null) {
            m_jStartDate.setText(Formats.TIMESTAMP.formatValue(date));
        }
    }
}
