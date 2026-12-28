//    KriolOS POS
//    Copyright (c) 2019-2026 KriolOS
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
package com.openbravo.pos.config;

import com.openbravo.basic.AppLocal;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.format.Formats;
import com.openbravo.pos.forms.SystemSettings;
import com.openbravo.pos.spi.core.PluginInfo;
import com.openbravo.pos.spi.core.PluginManager;
import com.openbravo.pos.spi.localization.LocalizationProvider;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.LayoutStyle;

/**
 * Locale and formatting configuration panel supporting both manual Legacy parameters
 * and pluggable {@link LocalizationProvider} SPI selection.
 *
 * @author adrianromero
 * @author KriolOS POS
 */
public class JPanelConfigLocale extends JPanel implements PanelConfig, ActionListener {

    private static final long serialVersionUID = 1L;
    private static final String DEFAULT_VALUE = "(Default)";
    private static final Font UI_FONT = new Font("Arial", Font.PLAIN, 14);

    private final DirtyManager dirty = new DirtyManager();

    /**
     * Creates new form JPanelConfigLocale
     */
    public JPanelConfigLocale() {

        initComponents();

        jrbLegacy.addActionListener(dirty);
        jrbSpi.addActionListener(dirty);
        jcboSpiProvider.addActionListener(dirty);
        jcboLocale.addActionListener(dirty);
        jcboInteger.addActionListener(dirty);
        jcboDouble.addActionListener(dirty);
        jcboCurrency.addActionListener(dirty);
        jcboPercent.addActionListener(dirty);
        jcboDate.addActionListener(dirty);
        jcboTime.addActionListener(dirty);
        jcboDatetime.addActionListener(dirty);

        populateSpiProviders();

        List<Locale> availableLocales = new ArrayList<>();
        addLocale(availableLocales, new Locale.Builder().setLanguage("ar").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("ar").setRegion("KW").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("bn").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("es").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("en").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("fr").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("hi").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("id").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("jv").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("pt").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("pt").setRegion("CV").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("pt").setRegion("MZ").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("ru").build());
        addLocale(availableLocales, new Locale.Builder().setLanguage("zh").setRegion("CN").build());

        Collections.sort(availableLocales, new LocaleComparator());

        jcboLocale.addItem(new LocaleInfo(null));
        for (Locale l : availableLocales) {
            jcboLocale.addItem(new LocaleInfo(l));
        }

        jcboInteger.addItem(DEFAULT_VALUE);
        jcboInteger.addItem("#0");
        jcboInteger.addItem("#,##0");

        jcboDouble.addItem(DEFAULT_VALUE);
        jcboDouble.addItem("#0.0");
        jcboDouble.addItem("#,##0.#");

        jcboCurrency.removeAllItems();
        jcboCurrency.addItem(DEFAULT_VALUE);
        CurrencyPatterns.getAllPatterns().forEach(jcboCurrency::addItem);

        jcboPercent.addItem(DEFAULT_VALUE);
        jcboPercent.addItem("#,##0.##%");

        jcboDate.addItem(DEFAULT_VALUE);
        jcboTime.addItem(DEFAULT_VALUE);
        jcboDatetime.addItem(DEFAULT_VALUE);

        jrbLegacy.setSelected(true);
        updateModeControls();

        setupListener();
        dirty.setDirty(false);
    }

    private void populateSpiProviders() {
        jcboSpiProvider.removeAllItems();
        PluginManager manager = PluginManager.getInstance();
        List<PluginInfo> plugins = manager.getPluginsByService(LocalizationProvider.class);
        if (plugins.isEmpty()) {
            jcboSpiProvider.addItem(new SpiProviderItem(null, AppLocal.getIntString("label.locale.spi.none")));
            return;
        }
        for (PluginInfo info : plugins) {
            LocalizationProvider provider = manager.getInstanceById(LocalizationProvider.class, info.id());
            String label = (provider != null && provider.getLocale() != null)
                    ? provider.getLocale().getDisplayName() + " [" + info.id() + "]"
                    : info.id();
            jcboSpiProvider.addItem(new SpiProviderItem(info.id(), label));
        }
    }

    private void setupListener() {
        ActionListener modeToggle = evt -> {
            updateModeControls();
            showHelp();
        };
        jrbLegacy.addActionListener(modeToggle);
        jrbSpi.addActionListener(modeToggle);
        jcboSpiProvider.addActionListener(this);
        jcboLocale.addActionListener(this);
        jcboInteger.addActionListener(this);
        jcboDouble.addActionListener(this);
        jcboCurrency.addActionListener(this);
        jcboPercent.addActionListener(this);
        jcboDate.addActionListener(this);
        jcboTime.addActionListener(this);
        jcboDatetime.addActionListener(this);
    }

    private void updateModeControls() {
        boolean legacy = jrbLegacy.isSelected();

        lblSpiProvider.setEnabled(!legacy);
        jcboSpiProvider.setEnabled(!legacy);

        lblLocale.setEnabled(legacy);
        jcboLocale.setEnabled(legacy);
        lblInteger.setEnabled(legacy);
        jcboInteger.setEnabled(legacy);
        lblDouble.setEnabled(legacy);
        jcboDouble.setEnabled(legacy);
        lblCurrency.setEnabled(legacy);
        jcboCurrency.setEnabled(legacy);
        lblPercent.setEnabled(legacy);
        jcboPercent.setEnabled(legacy);
        lblDate.setEnabled(legacy);
        jcboDate.setEnabled(legacy);
        lblTime.setEnabled(legacy);
        jcboTime.setEnabled(legacy);
        lblDateTime.setEnabled(legacy);
        jcboDatetime.setEnabled(legacy);
    }

    private void addLocale(List<Locale> ll, Locale l) {
        if (!ll.contains(l)) {
            ll.add(l);
        }
    }

    @Override
    public boolean hasChanged() {
        return dirty.isDirty();
    }

    @Override
    public Component getConfigComponent() {
        return this;
    }

    @Override
    public void loadProperties(AppConfig config) {
        String mode = SystemSettings.readConfigValue(config, SystemSettings.KEY_LOCALE_PROVIDER_MODE);
        boolean useSpi = SystemSettings.MODE_SPI.equalsIgnoreCase(mode != null ? mode.trim() : "");
        jrbSpi.setSelected(useSpi);
        jrbLegacy.setSelected(!useSpi);

        String spiId = SystemSettings.readConfigValue(config, SystemSettings.KEY_LOCALE_SPI_ID);
        int spiMatchedIndex = 0;
        if (spiId != null && !spiId.isBlank()) {
            for (int i = 0; i < jcboSpiProvider.getItemCount(); i++) {
                SpiProviderItem item = jcboSpiProvider.getItemAt(i);
                if (item != null && spiId.trim().equals(item.id())) {
                    spiMatchedIndex = i;
                    break;
                }
            }
        }
        if (jcboSpiProvider.getItemCount() > 0) {
            jcboSpiProvider.setSelectedIndex(spiMatchedIndex);
        }

        var configuredLocale = SystemSettings.resolveConfiguredLocale(config);
        int matchedIndex = 0;
        if (configuredLocale.isPresent()) {
            Locale target = configuredLocale.get();
            for (int i = 0; i < jcboLocale.getItemCount(); i++) {
                LocaleInfo l = jcboLocale.getItemAt(i);
                if (target.equals(l.getLocale())) {
                    matchedIndex = i;
                    break;
                }
            }
        }
        jcboLocale.setSelectedIndex(matchedIndex);

        jcboInteger.setSelectedItem(writeWithDefault(config.getProperty("format.integer")));
        jcboDouble.setSelectedItem(writeWithDefault(config.getProperty("format.double")));
        jcboCurrency.setSelectedItem(writeWithDefault(config.getProperty("format.currency")));
        jcboPercent.setSelectedItem(writeWithDefault(config.getProperty("format.percent")));
        jcboDate.setSelectedItem(writeWithDefault(config.getProperty("format.date")));
        jcboTime.setSelectedItem(writeWithDefault(config.getProperty("format.time")));
        jcboDatetime.setSelectedItem(writeWithDefault(config.getProperty("format.datetime")));

        updateModeControls();
        dirty.setDirty(false);
    }

    private void showHelp() {
        LocaleInfo selected = (LocaleInfo) jcboLocale.getSelectedItem();
        Locale locale = (selected != null && selected.getLocale() != null) ? selected.getLocale() : Locale.getDefault();

        Date nowDate = new Date();

        jcboLocale.setToolTipText("<html>Locale IETF BCP 47 Tag: " + locale.toLanguageTag());
        jcboInteger.setToolTipText("<html>Integer formatted(123): " + Formats.INT.formatValue(123));
        jcboDouble.setToolTipText("<html>Double formatted(123.52): " + Formats.DOUBLE.formatValue(123.52));
        jcboCurrency.setToolTipText("<html>Currency formatted(123.55): " + Formats.CURRENCY.formatValue(123.55));
        jcboPercent.setToolTipText("<html>Percentage formatted(0.23): " + Formats.PERCENT.formatValue(0.23));
        jcboDate.setToolTipText("<html>Date formatted(now): " + Formats.DATE.formatValue(nowDate));
        jcboTime.setToolTipText("<html>Time formatted(now): " + Formats.TIME.formatValue(nowDate));
        jcboDatetime.setToolTipText("<html>Timestamp formatted(now): " + Formats.TIMESTAMP.formatValue(nowDate));
    }

    @Override
    public void saveProperties(AppConfig config) {
        boolean useSpi = jrbSpi.isSelected();
        config.setProperty(SystemSettings.KEY_LOCALE_PROVIDER_MODE,
                useSpi ? SystemSettings.MODE_SPI : SystemSettings.MODE_LEGACY);

        SpiProviderItem selectedSpi = (SpiProviderItem) jcboSpiProvider.getSelectedItem();
        config.setProperty(SystemSettings.KEY_LOCALE_SPI_ID,
                (selectedSpi != null && selectedSpi.id() != null) ? selectedSpi.id() : "");

        LocaleInfo selectedLocale = (LocaleInfo) jcboLocale.getSelectedItem();
        Locale l = (selectedLocale != null) ? selectedLocale.getLocale() : null;
        if (l == null || l == Locale.ROOT) {
            config.setProperty("user.language", "");
            config.setProperty("user.country", "");
            config.setProperty("user.variant", "");
        } else {
            config.setProperty("user.language", l.getLanguage());
            config.setProperty("user.country", l.getCountry());
            config.setProperty("user.variant", l.getVariant());
        }

        config.setProperty("format.integer", readWithDefault(jcboInteger.getSelectedItem()));
        config.setProperty("format.double", readWithDefault(jcboDouble.getSelectedItem()));
        config.setProperty("format.currency", readWithDefault(jcboCurrency.getSelectedItem()));
        config.setProperty("format.percent", readWithDefault(jcboPercent.getSelectedItem()));
        config.setProperty("format.date", readWithDefault(jcboDate.getSelectedItem()));
        config.setProperty("format.time", readWithDefault(jcboTime.getSelectedItem()));
        config.setProperty("format.datetime", readWithDefault(jcboDatetime.getSelectedItem()));

        dirty.setDirty(false);
    }

    private String readWithDefault(Object value) {
        if (value == null || DEFAULT_VALUE.equals(value)) {
            return "";
        } else {
            return value.toString();
        }
    }

    private Object writeWithDefault(String value) {
        if (value == null || value.isEmpty() || DEFAULT_VALUE.equals(value)) {
            return DEFAULT_VALUE;
        } else {
            return value;
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        showHelp();
    }

    /**
     * Value object representing a discovered {@link LocalizationProvider} SPI entry.
     */
    record SpiProviderItem(String id, String displayLabel) {
        @Override
        public String toString() {
            return displayLabel;
        }
    }

    private static class LocaleInfo {

        private final Locale locale;

        public LocaleInfo(Locale locale) {
            this.locale = locale;
        }

        public Locale getLocale() {
            return (locale == null) ? Locale.ROOT : locale;
        }

        @Override
        public String toString() {
            return (locale == null || locale == Locale.ROOT)
                    ? "(System default)"
                    : locale.getDisplayName();
        }
    }

    private void initComponents() {

        setName("kriolos:config:locale");

        jPanel1 = new JPanel();
        lblMode = createFieldLabel(AppLocal.getIntString("label.locale.mode"));
        jrbLegacy = new JRadioButton(AppLocal.getIntString("label.locale.mode.legacy"));
        jrbSpi = new JRadioButton(AppLocal.getIntString("label.locale.mode.spi"));
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(jrbLegacy);
        modeGroup.add(jrbSpi);

        jrbLegacy.setFont(UI_FONT);
        jrbLegacy.setOpaque(false);
        jrbSpi.setFont(UI_FONT);
        jrbSpi.setOpaque(false);

        lblSpiProvider = createFieldLabel(AppLocal.getIntString("label.locale.spi.provider"));
        jcboSpiProvider = new JComboBox<>();
        jcboSpiProvider.setFont(UI_FONT);
        Dimension spiDim = new Dimension(320, 30);
        jcboSpiProvider.setMaximumSize(spiDim);
        jcboSpiProvider.setMinimumSize(spiDim);
        jcboSpiProvider.setPreferredSize(spiDim);

        lblLocale = createFieldLabel(AppLocal.getIntString("label.locale"));
        jcboLocale = createComboBox(false);
        lblInteger = createFieldLabel(AppLocal.getIntString("label.integer"));
        jcboInteger = createComboBox(true);
        lblDouble = createFieldLabel(AppLocal.getIntString("label.double"));
        jcboDouble = createComboBox(true);
        lblCurrency = createFieldLabel(AppLocal.getIntString("label.currency"));
        jcboCurrency = createComboBox(true);
        lblPercent = createFieldLabel(AppLocal.getIntString("label.percent"));
        jcboPercent = createComboBox(true);
        lblDate = createFieldLabel(AppLocal.getIntString("label.date"));
        jcboDate = createComboBox(true);
        lblTime = createFieldLabel(AppLocal.getIntString("label.time"));
        jcboTime = createComboBox(true);
        lblDateTime = createFieldLabel(AppLocal.getIntString("label.datetime"));
        jcboDatetime = createComboBox(true);

        setMinimumSize(new Dimension(0, 0));
        setOpaque(false);
        setPreferredSize(new Dimension(650, 480));

        jPanel1.setMaximumSize(new Dimension(600, 460));
        jPanel1.setOpaque(false);
        jPanel1.setPreferredSize(new Dimension(520, 420));

        GroupLayout jPanel1Layout = new GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblMode, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jrbLegacy)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jrbSpi))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblSpiProvider, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboSpiProvider, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblLocale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboLocale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblInteger, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboInteger, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblDouble, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboDouble, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblCurrency, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboCurrency, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblPercent, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboPercent, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblTime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboTime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(lblDateTime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jcboDatetime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMode, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jrbLegacy)
                    .addComponent(jrbSpi))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSpiProvider, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboSpiProvider, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblLocale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboLocale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblInteger, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboInteger, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDouble, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboDouble, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCurrency, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboCurrency, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPercent, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboPercent, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboTime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDateTime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jcboDatetime, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(2, 2, 2)
                .addComponent(jPanel1, GroupLayout.DEFAULT_SIZE, 472, Short.MAX_VALUE)
                .addContainerGap())
        );

        jrbLegacy.setName("kriolos:config:locale:mode-legacy");
        jrbSpi.setName("kriolos:config:locale:mode-spi");
        jcboSpiProvider.setName("kriolos:config:locale:spi-provider");
        jcboLocale.setName("kriolos:config:locale:locale");
        jcboCurrency.setName("kriolos:config:locale:currency");
        jcboDate.setName("kriolos:config:locale:date");
    }

    private static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UI_FONT);
        Dimension dim = new Dimension(150, 30);
        label.setMaximumSize(dim);
        label.setMinimumSize(dim);
        label.setPreferredSize(dim);
        return label;
    }

    private static <T> JComboBox<T> createComboBox(boolean editable) {
        JComboBox<T> combo = new JComboBox<>();
        combo.setEditable(editable);
        combo.setFont(UI_FONT);
        Dimension dim = new Dimension(200, 30);
        combo.setMaximumSize(dim);
        combo.setMinimumSize(dim);
        combo.setPreferredSize(dim);
        return combo;
    }

    private JPanel jPanel1;
    private JLabel lblMode;
    private JRadioButton jrbLegacy;
    private JRadioButton jrbSpi;
    private JLabel lblSpiProvider;
    private JComboBox<SpiProviderItem> jcboSpiProvider;
    private JComboBox<String> jcboCurrency;
    private JComboBox<String> jcboDate;
    private JComboBox<String> jcboDatetime;
    private JComboBox<String> jcboDouble;
    private JComboBox<String> jcboInteger;
    private JComboBox<LocaleInfo> jcboLocale;
    private JComboBox<String> jcboPercent;
    private JComboBox<String> jcboTime;
    private JLabel lblCurrency;
    private JLabel lblDate;
    private JLabel lblDateTime;
    private JLabel lblDouble;
    private JLabel lblInteger;
    private JLabel lblLocale;
    private JLabel lblPercent;
    private JLabel lblTime;
}
