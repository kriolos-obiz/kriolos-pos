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
package com.openbravo.pos.imports;

import com.openbravo.pos.spi.config.AppProperties;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.panels.JPanelView;
import com.csvreader.CsvReader;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.loader.*;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.pos.catalog.CreateCategoryCommand;
import com.openbravo.pos.inventory.DataLogicInventory;
import com.openbravo.pos.inventory.TaxCategoryInfo;
import com.openbravo.pos.pim.DataLogicPIM;
import com.openbravo.pos.sales.DataLogicTax;
import com.openbravo.pos.sales.TaxService;
import com.openbravo.pos.sales.TaxesLogic;
import com.openbravo.pos.suppliers.SupplierService;
import com.openbravo.pos.suppliers.SupplierCreateCommand;
import com.openbravo.pos.ticket.ProductInfoExt;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * GUI and code for importing Products from a CSV file 
 * 
 * Allow to add or update many products quickly and easily.
 *
 */
@SuppressWarnings({"rawtypes", "removal", "unchecked"})
public class JPanelCSVImport extends JPanel implements JPanelView {
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JPanelCSVImport.class.getName());

    private ArrayList<String> Headers = new ArrayList<>();
    private Session dbSession;
    private String csvFileName;
    private Double dOriginalRate = 0.0;
    private String dCategory;
    private String dSupplier;
    private String csvMessage = "";
    private CsvReader products;
    private double oldSellPrice = 0;
    private double oldBuyPrice = 0;
    private int currentRecord;
    private int rowCount = 0;
    private String last_folder;

    private static String category_default = "[ USE DEFAULT CATEGORY ]";
    private static String reject_bad_category = "[ REJECT ITEMS WITH BAD CATEGORIES ]";
    private static String supplier_default = "[ USE DEFAULT SUPPLIER ]";
    private static String reject_bad_supplier = "[ REJECT ITEMS WITH BAD SUPPLIER ]";

    private TaxService taxService;
    @Deprecated
    private DataLogicTax m_dlTax;
    private DataLogicSystem m_dlSystem;
    private DataLogicInventory m_dlInventory;
    private ImportService importService;
    private DataLogicImport m_dlImport;
    private SupplierService supplierDataLogic;
    private CatalogService catalogService;
    private DataLogicPIM dataLogicPIM;

    protected SaveProvider spr;

    private String Category;
    private String categoryName;
    private String categoryParentid;
    private Integer categoryCatorder;
    private List<TaxCategoryInfo> taxCategoryInfos;
    private ComboBoxValModel<Object> m_CategoryModel;
    private HashMap cat_list = new HashMap();
    private ArrayList badCategories = new ArrayList();

    private String productReference;
    private String productBarcode;
    private String productName;
    private Double productBuyPrice;
    private Double productSellPrice;
    private String productTax;

    private String Supplier;
    private String supplierName;
    private SentenceList m_sentsupp;
    private ComboBoxValModel<Object> m_SupplierModel;
    private HashMap supp_list = new HashMap();
    private ArrayList badSuppliers = new ArrayList();

    private SentenceList taxsent;
    private TaxesLogic taxeslogic;

    private DocumentListener documentListener;
    private ProductInfoExt prodInfo;
    private String recordType = null;

    private int newRecords = 0;
    private int invalidRecords = 0;
    private int priceUpdates = 0;
    private int missingData = 0;
    private int noChanges = 0;
    private int badPrice = 0;

    private double dTaxRate;

    private Integer progress = 0;


    /**
     * Constructs a new JPanelCSVImport object
     *
     * @param oApp AppView
     */
    public JPanelCSVImport(AppView oApp) {
        initComponents();

        dbSession = oApp.getSession();
        
        AppProperties props = oApp.getProperties();
        
        CatalogService resolvedCatalog = null;
        try {
            resolvedCatalog = oApp.getBean(CatalogService.class);
        } catch (BeanFactoryException ignored) {
        }
        if (resolvedCatalog == null) {
            DataLogicPIM fallback = new DataLogicPIM();
            fallback.init(dbSession);
            resolvedCatalog = fallback;
        }
        this.catalogService = resolvedCatalog;
        this.dataLogicPIM = (this.catalogService instanceof DataLogicPIM) ? (DataLogicPIM) this.catalogService : null;
        
        this.supplierDataLogic = oApp.getBean(SupplierService.class);

        TaxService resolvedTax = null;
        try {
            resolvedTax = oApp.getBean(TaxService.class);
        } catch (BeanFactoryException ignored) {
        }
        if (resolvedTax == null) {
            DataLogicTax fallback = new DataLogicTax();
            fallback.init(dbSession);
            resolvedTax = fallback;
        }
        this.taxService = resolvedTax;
        this.m_dlTax = (this.taxService instanceof DataLogicTax) ? (DataLogicTax) this.taxService : null;

        m_dlSystem = new DataLogicSystem();
        m_dlSystem.init(dbSession);

        m_dlInventory = new DataLogicInventory();
        m_dlInventory.init(dbSession);

        ImportService resolvedImport = null;
        try {
            resolvedImport = oApp.getBean(ImportService.class);
        } catch (BeanFactoryException ignored) {
        }
        if (resolvedImport == null) {
            DataLogicImport fallback = new DataLogicImport();
            fallback.init(dbSession);
            resolvedImport = fallback;
        }
        this.importService = resolvedImport;
        this.m_dlImport = (this.importService instanceof DataLogicImport) ? (DataLogicImport) this.importService : null;

        spr = catalogService.getProductSaveProvider();

        last_folder = props.getProperty("CSV.last_folder");

        jFileName.getDocument().addDocumentListener(documentListener);

        documentListener = new DocumentListener() {
            @Override
            public void changedUpdate(DocumentEvent documentEvent) {
                jHeaderRead.setEnabled(true);
            }

            @Override
            public void insertUpdate(DocumentEvent documentEvent) {
                if (!"".equals(jFileName.getText().trim())) {
                    jHeaderRead.setEnabled(true);
                }
            }

            @Override
            public void removeUpdate(DocumentEvent documentEvent) {
                if (jFileName.getText().trim().equals("")) {
                    jHeaderRead.setEnabled(false);
                }
            }
        };
        jFileName.getDocument().addDocumentListener(documentListener);

    }

    /**
     * Reads the headers from the CSV file and initializes subsequent form
     * fields. This function first reads the headers from the CSVFileName file,
     * then puts them into the header combo boxes and enables the other form
     * inputs.
     *
     * @param CSVFileName Name of the file (including the path) to open and read
     * CSV data from
     * @throws IOException If there is an issue reading the CSV file
     */
    private void GetheadersFromFile(String CSVFileName) throws IOException {

        File f = new File(CSVFileName);
        if (f.exists()) {
//            products = new CsvReader(CSVFileName, ',' ,Charset.forName("UTF-8"));
            products = new CsvReader(CSVFileName, ',', Charset.forName(jCBiso.getSelectedItem().toString()));
            products.setDelimiter(((String) jComboSeparator.getSelectedItem()).charAt(0));
            products.readHeaders();

            if (products.getHeaderCount() < 5) {
                JOptionPane.showMessageDialog(this,
                        "Incorrect header in your source file",
                        "Header Error",
                        JOptionPane.WARNING_MESSAGE);
                products.close();
                return;
            }
            rowCount = 0;
            int i = 0;
            Headers.clear();
            Headers.add("");
            jComboName.addItem("");
            jComboReference.addItem("");
            jComboBarcode.addItem("");
            jComboBuy.addItem("");
            jComboSell.addItem("");
            jComboTax.addItem("");
            jComboCategory.addItem("");
            jComboSupplier.addItem("");

            while (i < products.getHeaderCount()) {
                jComboName.addItem(products.getHeader(i));
                jComboReference.addItem(products.getHeader(i));
                jComboBarcode.addItem(products.getHeader(i));
                jComboBuy.addItem(products.getHeader(i));
                jComboSell.addItem(products.getHeader(i));
                jComboTax.addItem(products.getHeader(i));
                jComboCategory.addItem(products.getHeader(i));
                jComboSupplier.addItem(products.getHeader(i));

                Headers.add(products.getHeader(i));
                ++i;
            }

            enableCheckBoxes();

            while (products.readRecord()) {
                System.out.println(products.getRawRecord());
                ++rowCount;
            }

            jTextRecords.setText(Long.toString(rowCount));

            products.close();

        } else {
            JOptionPane.showMessageDialog(this, "Unable to locate csv file: "
                    + CSVFileName,
                    "File not found",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Enables all the selection options on the for to allow the user to
     * interact with the routine.
     *
     */
    private void enableCheckBoxes() {
        jHeaderRead.setEnabled(false);
        jImport.setEnabled(false);
        jbtnReset.setEnabled(true);
        jComboReference.setEnabled(true);
        jComboName.setEnabled(true);
        jComboBarcode.setEnabled(true);
        jComboBuy.setEnabled(true);
        jComboSell.setEnabled(true);
        jComboTax.setEnabled(true);
        jComboCategory.setEnabled(true);
        jComboDefaultCategory.setEnabled(true);
        jComboSupplier.setEnabled(true);
        jComboDefaultSupplier.setEnabled(true);

        jCheckInCatalogue.setEnabled(true);
        jCheckSellIncTax.setEnabled(true);
    }

    /**
     * Pushes the Import process into a new thread so it doesn't interfere with
     * the UI responsiveness.
     */
    private void setWorker() {
        progress = 0;
        importProgressBar.setStringPainted(true);

        final SwingWorker<Integer, Integer> pbWorker;
        pbWorker = new SwingWorker<Integer, Integer>() {

            @Override
            protected Integer doInBackground() throws Exception {
                while ((progress >= 0) && (progress < 100)) {
                    Thread.sleep(50);
                    this.publish(progress);
                }
                this.publish(100);
                this.done();
                return 100;
            }

            @Override
            protected void process(final List<Integer> chunks) {
                importProgressBar.setValue(chunks.get(0));
                if (progress > 100) {
                    progress = 100;
                    importProgressBar.setString("Imported 100%");
                } else {
                    importProgressBar.setString("Imported " + progress + "%");
                }
            }
        };
        pbWorker.execute();
    }

    /**
     * Runs the setWorker.
     *
     */
    private class workProcess implements Runnable {

        @Override
        public void run() {
            try {
                ImportCsvFile(jFileName.getText());
            } catch (IOException ex) {
                LOGGER.log(Level.WARNING, null, ex);
            }
        }
    }

    /**
     * Imports the CSV File using specifications from the form.
     *
     * @param CSVFileName Name of the file (including path) to import.
     * @throws IOException If there are file reading issues.
     */
    private void ImportCsvFile(String CSVFileName) throws IOException {

        File f = new File(CSVFileName);
        if (f.exists()) {
            importProgressBar.setString("Starting...");
            importProgressBar.setVisible(true);
            jImport.setEnabled(false);

// Read file
//            products = new CsvReader(CSVFileName, ',' ,Charset.forName("UTF-8"));
            products = new CsvReader(CSVFileName, ',', Charset.forName(jCBiso.getSelectedItem().toString()));

            products.setDelimiter(((String) jComboSeparator.getSelectedItem()).charAt(0));
            products.readHeaders();

            currentRecord = 0;

            while (products.readRecord()) {
                productReference = products.get((String) jComboReference.getSelectedItem());
                productName = products.get((String) jComboName.getSelectedItem());
                productBarcode = products.get((String) jComboBarcode.getSelectedItem());
                String BuyPrice = products.get((String) jComboBuy.getSelectedItem());
                String SellPrice = products.get((String) jComboSell.getSelectedItem());
                productTax = products.get((String) jComboTax.getSelectedItem());

                Category = products.get((String) jComboCategory.getSelectedItem());
                Supplier = products.get((String) jComboSupplier.getSelectedItem());

                currentRecord++;
                progress = currentRecord;

// Strip Currencies Dollar GBP, euro 
                BuyPrice = StringUtils.replaceChars(BuyPrice, "$", "");
                SellPrice = StringUtils.replaceChars(SellPrice, "$", "");

                BuyPrice = StringUtils.replaceChars(BuyPrice, "£", "");
                SellPrice = StringUtils.replaceChars(SellPrice, "£", "");

                BuyPrice = StringUtils.replaceChars(BuyPrice, "€", "");
                SellPrice = StringUtils.replaceChars(SellPrice, "€", "");

                dCategory = getCategory();
                if ("Bad Category".equals(dCategory)) {
                    csvMessage = "Bad category details";
                } else {
                    csvMessage = "Missing data or Invalid number";
                }

                dSupplier = getSupplier();
                if ("Bad Supplier".equals(dSupplier)) {
                    csvMessage = "Bad Supplier details";
                } else {
                    csvMessage = "Missing data or Invalid number";
                }

                if (validateNumber(BuyPrice)) {
                    productBuyPrice = Double.parseDouble(BuyPrice);
                } else {
                    productBuyPrice = null;
                }

                if (validateNumber(SellPrice)) {
                    productSellPrice = getSellPrice(SellPrice);
                } else {
                    productSellPrice = null;
                }

                if ("".equals(productReference)
                        //                        | "".equals(productName)
                        | "".equals(productBarcode)
                        | "".equals(BuyPrice)
                        | "".equals(SellPrice)
                        | "".equals(productTax)
                        | productBuyPrice == null
                        | productSellPrice == null
                        | "Bad Category".equals(dCategory)) {

                    if (productBuyPrice == null
                            | productSellPrice == null) {
                        badPrice++;
                    } else {
                        missingData++;
                    }
                    createCSVEntry(csvMessage, null, null);
                } else {

                    recordType = getRecord();
                    switch (recordType) {
                        case "new":
                            createProduct("new");
                            newRecords++;
                            createCSVEntry("New product", null, null);
                            break;
                        case "Name change":
                        case "Barcode change":
                        case "Reference change":
                        case "Duplicate Reference found.":
                        case "Duplicate Barcode found.":
                        case "Duplicate Description found.":
                            createProduct("new");
                            newRecords++;
                            createCSVEntry("New product", null, null);
                            break;
                        case "Tax change":
                        case "Exception":
                            invalidRecords++;
                            createCSVEntry(recordType, null, null);
                            break;
                        default:
                            updateRecord(recordType);
                            break;
                    }
                }
            }
            products.close();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Unable to locate "
                    + CSVFileName,
                    "File not found",
                    JOptionPane.WARNING_MESSAGE);
        }

        jTextNew.setText(Integer.toString(newRecords));
        jTextUpdate.setText(Integer.toString(priceUpdates));
        jTextInvalid.setText(Integer.toString(invalidRecords));
        jTextMissing.setText(Integer.toString(missingData));
        jTextNoChange.setText(Integer.toString(noChanges));
        jTextBadPrice.setText(Integer.toString(badPrice));
        if (badCategories.size() == 1 && badCategories.get(0) == "") {
            jTextBadCats.setText("0");
        } else {
            jTextBadCats.setText(Integer.toString(badCategories.size()));
        }

        JOptionPane.showMessageDialog(this,
                "Import Complete",
                "Imported",
                JOptionPane.WARNING_MESSAGE);

        progress = 100;
        importProgressBar.setValue(progress);
        importProgressBar.setString("Imported : " + progress + " records");
//        }
    }

    /**
     * Tests <code>testString</code> for validity as a number
     *
     * @param testString the string to be checked
     * @return True if a real number False if not
     */
    private Boolean validateNumber(String testString) {
        try {
            Double.parseDouble(testString);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Lookup for an existing Product'dbSession Category CategoryID as string.
     */
    private String getCategory() {

        if (jComboCategory.getSelectedItem() != category_default) {
            String cat = (String) cat_list.get(Category);

            if (cat != null) {
                return cat;
            }
        }

        if (!Category.equals("")) {
            String newCategoryId = UUID.randomUUID().toString();

            try {
                catalogService.createCategory(CreateCategoryCommand.of(newCategoryId, Category, true));

                cat_list = new HashMap<>();
                for (Object category : taxCategoryInfos) {
                    m_CategoryModel.setSelectedItem(category);
                    cat_list.put(category.toString(), m_CategoryModel.getSelectedKey().toString());
                }
                String cat = (String) cat_list.get(Category);
                return cat;
            } catch (BasicException ex) {
                LOGGER.log(Level.WARNING, null, ex);
            }
        }

        if (!badCategories.contains(Category)) {
            badCategories.add(Category.trim());                                 // Save a list of the bad categories
        }
        return (jComboDefaultCategory.getSelectedItem() == reject_bad_category)
                ? "Bad Category"
                : (String) cat_list.get(m_CategoryModel.getSelectedText());
    }

    /**
     * Grab Supplier from Import file.
     *
     */
    private String getSupplier() {

        if (jComboSupplier.getSelectedItem() != supplier_default) {
            String supp = (String) supp_list.get(Supplier);

            if (supp != null) {
                return supp;
            }
        }

        if (!Supplier.equals("")) {
            SupplierCreateCommand newSupplier = new SupplierCreateCommand(
                    UUID.randomUUID().toString(), Supplier, Supplier, true);

            try {
                supplierDataLogic.createSupplier(newSupplier);

                supp_list = new HashMap<>();
                for (Object supplier : m_sentsupp.list()) {
                    m_SupplierModel.setSelectedItem(supplier);
                    supp_list.put(supplier.toString(), m_SupplierModel.getSelectedKey().toString());
                }
                String supp = (String) supp_list.get(Supplier);
                return supp;
            } catch (BasicException ex) {
                LOGGER.log(Level.WARNING, null, ex);
            }
        }

        if (!badSuppliers.contains(Supplier)) {
            badSuppliers.add(Supplier.trim());
        }
        return (jComboDefaultSupplier.getSelectedItem() == reject_bad_supplier)
                ? "Bad Supplier"
                : (String) supp_list.get(m_SupplierModel.getSelectedText());
    }

    /**
     * Adjusts the sell price for included taxes
     *
     * @param pSellPrice sell price to be converted
     * @return sell price after adjustment for included taxes and converted to
     * double
     */
    private Double getSellPrice(String pSellPrice) {

        // Get the Tax Rate from the Import file
        dTaxRate = taxeslogic.getTaxRate(productTax);

        if (jCheckSellIncTax.isSelected()) {
            productSellPrice = Double.parseDouble(pSellPrice) / (1 + dTaxRate);
            return productSellPrice;
        } else {
            return Double.parseDouble(pSellPrice);
        }
    }

    /**
     * Updated the record in the database with the new prices and category if
     * needed.
     *
     * @param pID Unique product id of the record to be updated It then creates
     * an updated record for the product, subject to the prices being different
     *
     */
    private void updateRecord(String pID) {
        prodInfo = new ProductInfoExt();
        try {
            prodInfo = catalogService.getProductInfo(pID);
            dOriginalRate = taxeslogic.getTaxRate(prodInfo.getTaxCategoryID());
            dCategory = ((String) cat_list.get(prodInfo.getCategoryID())
                    == null) ? prodInfo.getCategoryID()
                            : (String) cat_list.get(prodInfo.getCategoryID());
            oldBuyPrice = prodInfo.getPriceBuy();
            oldSellPrice = prodInfo.getPriceSell();
//            productSellPrice *= (1 + dOriginalRate);

            dSupplier = ((String) supp_list.get(prodInfo.getSupplierID())
                    == null) ? prodInfo.getSupplierID()
                            : (String) supp_list.get(prodInfo.getSupplierID());

            if ((oldBuyPrice != productBuyPrice)
                    || (oldSellPrice != productSellPrice)) {
                createCSVEntry("Updated Price Details", oldBuyPrice,
                        jCheckSellIncTax.isSelected()
                        ? oldSellPrice * (1 + dOriginalRate)
                        : oldSellPrice);
                createProduct("update");
                priceUpdates++;
            } else {
                noChanges++;
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
    }

    /**
     * Gets the title of the current panel
     *
     * @return The name of the panel
     */
    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CSVImport");
    }

    /**
     * Returns this object
     *
     * @return
     */
    @Override
    public JComponent getComponent() {
        return this;
    }

    /**
     * Loads Tax and Category data into their combo boxes.
     *
     * @throws com.openbravo.basic.BasicException
     */
    @Override
    public void activate() throws BasicException {
        // Get tax details and logic
        taxsent = taxService.getTaxList();
        taxeslogic = new TaxesLogic(taxsent.list());

        // Get categories list
        taxCategoryInfos = taxService.getTaxCategoriesListAll();
        m_CategoryModel = new ComboBoxValModel<>(taxCategoryInfos);
        m_CategoryModel.add(reject_bad_category);
        jComboDefaultCategory.setModel(m_CategoryModel);

        // Build the cat_list for later use
        cat_list = new HashMap<>();
        for (Object category : taxCategoryInfos) {
            m_CategoryModel.setSelectedItem(category);
            cat_list.put(category.toString(), m_CategoryModel.getSelectedKey().toString());
        }

        // Get suppliers list
        m_sentsupp = supplierDataLogic.getSuppList();
        m_SupplierModel = new ComboBoxValModel<>(m_sentsupp.list());
        m_SupplierModel.add(reject_bad_supplier);
        jComboDefaultSupplier.setModel(m_SupplierModel);

        // Build the supp_list for later
        supp_list = new HashMap<>();
        for (Object supplier : m_sentsupp.list()) {
            m_SupplierModel.setSelectedItem(supplier);
            supp_list.put(supplier.toString(), m_SupplierModel.getSelectedKey().toString());
        }

        // reset the selected to the first in the list
        m_CategoryModel.setSelectedItem(null);
        m_SupplierModel.setSelectedItem(null);

        // Set the column delimiter
        jComboSeparator.removeAllItems();
        jComboSeparator.addItem(",");
        jComboSeparator.addItem(";");
        jComboSeparator.addItem("~");
        jComboSeparator.addItem("^");

    }

    /**
     * Resets all the form fields
     */
    public void resetFields() {
        // Clear the form
        jComboReference.removeAllItems();
        jComboReference.setEnabled(false);

        jComboName.removeAllItems();
        jComboName.setEnabled(false);

        jComboBarcode.removeAllItems();
        jComboBarcode.setEnabled(false);

        jComboBuy.removeAllItems();
        jComboBuy.setEnabled(false);

        jComboSell.removeAllItems();
        jComboSell.setEnabled(false);

        jComboTax.removeAllItems();
        jComboTax.setEnabled(false);

        jComboCategory.removeAllItems();
        jComboCategory.setEnabled(false);
        jComboDefaultCategory.setEnabled(false);

        jComboSupplier.removeAllItems();
        jComboSupplier.setEnabled(false);
        jComboDefaultSupplier.setEnabled(false);

        jImport.setEnabled(false);
        jbtnReset.setEnabled(true);
        jHeaderRead.setEnabled(false);
        jCheckInCatalogue.setSelected(true);
        jCheckInCatalogue.setEnabled(true);
        jCheckSellIncTax.setSelected(true);
        jCheckSellIncTax.setEnabled(true);
        jFileName.setText(null);
        csvFileName = "";
        jTextNew.setText("");
        jTextUpdate.setText("");
        jTextInvalid.setText("");
        jTextMissing.setText("");
        jTextNoChange.setText("");
        jTextRecords.setText("");
        jTextBadPrice.setText("");
        jTextBadCats.setText("");

        progress = 0;

        Headers.clear();
        newRecords = 0;
        invalidRecords = 0;
        priceUpdates = 0;
        missingData = 0;
        noChanges = 0;
        badPrice = 0;
//        badCategories = 0;

    }

    /**
     * Checks the field mappings to ensure all compulsory fields have been
     * completed to allow import to proceed
     */
    public void checkFieldMapping() {
        if (jComboReference.getSelectedItem() != ""
                & jComboName.getSelectedItem() != ""
                & jComboBarcode.getSelectedItem() != ""
                & jComboBuy.getSelectedItem() != ""
                & jComboSell.getSelectedItem() != ""
                & jComboTax.getSelectedItem() != ""
                & jComboCategory.getSelectedItem() != ""
                & m_CategoryModel.getSelectedText() != null) {
            jImport.setEnabled(true);
            jbtnReset.setEnabled(true);
        } else {
            jImport.setEnabled(false);
            jbtnReset.setEnabled(false);
        }
    }

    /**
     * Deactivates and resets all form fields.
     *
     * @return
     */
    @Override
    public boolean deactivate() {
        resetFields();
        return true;
    }

    /**
     * Creates a new Category if it doesn't exist
     *
     * @param cType
     */
    public void createCategory(String cType) {

        Object[] mycat = new Object[7];
        mycat[0] = UUID.randomUUID().toString();                                // ID string
        mycat[1] = categoryName;                                                // Name string
        mycat[2] = categoryParentid;                                            // Parent String     
        mycat[3] = null;                                                        // Image
        mycat[4] = "<html><center><h4>" + categoryName;                         // Text tip string
        mycat[5] = true;                                                        // Show
        mycat[6] = categoryCatorder;                                            // Order 

        try {
            if ("new".equals(cType)) {
                spr.insertData(mycat);
            } else {
                spr.updateData(mycat);
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
    }

    /**
     *
     * @param sType
     */
    public void createSupplier(String sType) {

        Object[] mysupp = new Object[4];
        mysupp[0] = UUID.randomUUID().toString();                               // ID string
        mysupp[1] = supplierName;                                               // SearchKey
        mysupp[2] = supplierName;                                               // Name string
        mysupp[3] = true;                                                       // Visible     

        try {
            if ("new".equals(sType)) {
                spr.insertData(mysupp);
            } else {
                spr.updateData(mysupp);
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
    }

    /**
     *
     * @param pType
     */
    public void createProduct(String pType) {

        Object[] myprod = new Object[32];
        if ("new".equals(pType)) {
            myprod[0] = UUID.randomUUID().toString();
        } else {
            myprod[0] = prodInfo.getID();
        }                                                                       // ID string
        myprod[1] = productReference;                                           // Reference string
        myprod[2] = productBarcode;                                             // Barcode String     
        myprod[3] = null;                                                       // Barcode Type
        myprod[4] = productName;                                                // Name string        
        myprod[5] = productBuyPrice;                                            // Buy price double
        myprod[6] = productSellPrice;                                           // Sell price double        
        myprod[7] = dCategory;                                                  // Category string
        myprod[8] = productTax;                                                 // User Tax string 
        myprod[9] = null;                                                       // Attributeset string
        myprod[10] = 0.0;                                                       // Stock cost double
        myprod[11] = 0.0;                                                       // Stock volume double
        myprod[12] = null;                                                      // Image        
        myprod[13] = false;                                                     // IScomment flag (Attribute modifier)
        myprod[14] = false;                                                     // ISscale flag
        myprod[15] = false;                                                     // IsConstant flag
        myprod[16] = false;                                                     // PrintKB flag
        myprod[17] = false;                                                     // SendStatus flag        
        myprod[18] = false;                                                     // isService flag
        myprod[19] = null;                                                      // Attributes
        myprod[20] = "<html><center>" + productName;                            // Setup Display button    
        myprod[21] = false;                                                     // isVariable price flag
        myprod[22] = false;                                                     // Compulsory Att flag
        myprod[23] = "<html><center><h4>" + productName;                        // Text tip string
        myprod[24] = false;                                                     // Warranty flag
        myprod[25] = 0.0;                                                       // Stock Units
        myprod[26] = "1";                                                       // Printer         
        myprod[27] = dSupplier;                                                 // Supplier
        myprod[28] = "0";                                                       // UOM
        myprod[29] = null;                                                        // memodate
        myprod[30] = jCheckInCatalogue.isSelected();                            // In catalog flag
        myprod[31] = null;                                                      // catalog order                

        try {
            if ("new".equals(pType)) {
                spr.insertData(myprod);
                addStockCurrent("0", myprod[0].toString(), 0.0);
                importProgressBar.setString("Adding record " + progress);
            } else {
                spr.updateData(myprod);
                importProgressBar.setString("Updating record " + progress);
            }

        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
    }

    public void addStockCurrent(String LocationID, String ProductID, Double Units) throws BasicException {
        m_dlInventory.addStockEntry("0", ProductID, Units);
    }

    /**
     *
     * @param csvError
     * @param previousBuy
     * @param previousSell
     */
    public void createCSVEntry(String csvError, Double previousBuy, Double previousSell) {

        Object[] myprod = new Object[13];
        myprod[0] = UUID.randomUUID().toString();                               // ID string
        myprod[1] = Integer.toString(currentRecord);                            // Record number
        myprod[2] = csvError;                                                   // Error description
        myprod[3] = productReference;                                           // Reference string
        myprod[4] = productBarcode;                                             // Barcode String        
        myprod[5] = productName;                                                // Name string        
        myprod[6] = productBuyPrice;                                            // Buy price
        myprod[7] = productSellPrice;                                           // Sell price
        myprod[8] = previousBuy;                                                // Previous Buy price double
        myprod[9] = previousSell;                                               // Previous Sell price double
        myprod[10] = Category;                                                  // Category
        myprod[11] = productTax;                                                // Tax
        myprod[12] = Supplier;                                                  // Supplier
        try {
            this.importService.execAddCSVEntry(myprod);
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
    }

    /**
     *
     * @return
     */
    public String getRecord() {
        // Get record type using ImportService
        try {
            return this.importService.getProductRecordType(productReference, productBarcode, productName);
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
        return "Exception";
    }

    public ImportService getImportService() {
        return this.importService;
    }

    @Deprecated
    public DataLogicImport getDataLogicImport() {
        if (this.m_dlImport == null && this.importService instanceof DataLogicImport) {
            return (DataLogicImport) this.importService;
        }
        return this.m_dlImport;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    private void initComponents() {

        jFileChooserPanel = new JPanel();
        jLabel1 = new JLabel();
        jFileName = new JTextField();
        jbtnFileChoose = new JButton();
        jPanel1 = new JPanel();
        jComboReference = new JComboBox<>();
        jComboBarcode = new JComboBox<>();
        jComboName = new JComboBox<>();
        jComboBuy = new JComboBox<>();
        jComboSell = new JComboBox<>();
        jComboDefaultCategory = new JComboBox<>();
        jComboTax = new JComboBox<>();
        jLabel3 = new JLabel();
        jLabel4 = new JLabel();
        jLabel5 = new JLabel();
        jLabel10 = new JLabel();
        jLabel11 = new JLabel();
        jLabel7 = new JLabel();
        jCheckInCatalogue = new JCheckBox();
        jLabel8 = new JLabel();
        jCheckSellIncTax = new JCheckBox();
        jLabel12 = new JLabel();
        jComboCategory = new JComboBox<>();
        jLabel20 = new JLabel();
        jImport = new JButton();
        jLabel6 = new JLabel();
        jbtnReset = new JButton();
        jComboSupplier = new JComboBox<>();
        jLabel21 = new JLabel();
        jLabel22 = new JLabel();
        jComboDefaultSupplier = new JComboBox<>();
        jLabel17 = new JLabel();
        jLabel18 = new JLabel();
        jHeaderRead = new JButton();
        jPanelStatus = new JPanel();
        jLabel9 = new JLabel();
        jLabel14 = new JLabel();
        jLabel16 = new JLabel();
        jTextUpdates = new JLabel();
        jLabel2 = new JLabel();
        jLabel15 = new JLabel();
        jLabel13 = new JLabel();
        jTextRecords = new JTextField();
        jTextNew = new JTextField();
        jTextInvalid = new JTextField();
        jTextUpdate = new JTextField();
        jTextMissing = new JTextField();
        jTextBadPrice = new JTextField();
        jTextNoChange = new JTextField();
        jLabel19 = new JLabel();
        jTextBadCats = new JTextField();
        jComboSeparator = new JComboBox<>();
        importProgressBar = new JProgressBar();
        jLblImportNotice = new JLabel();
        jCBiso = new JComboBox<>();

        setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        setMaximumSize(new java.awt.Dimension(750, 550));
        setMinimumSize(new java.awt.Dimension(750, 550));
        setOpaque(false);
        setPreferredSize(new java.awt.Dimension(750, 550));

        jLabel1.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        java.util.ResourceBundle bundle = java.util.ResourceBundle.getBundle("pos_messages"); // NOI18N
        jLabel1.setText(bundle.getString("label.csvfile")); // NOI18N
        jLabel1.setPreferredSize(new java.awt.Dimension(100, 30));

        jFileName.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jFileName.setMaximumSize(new java.awt.Dimension(400, 45));
        jFileName.setName(""); // NOI18N
        jFileName.setPreferredSize(new java.awt.Dimension(400, 45));
        jFileName.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jFileNameActionPerformed();
            }
        });

        jbtnFileChoose.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/fileopen.png"))); // NOI18N
        jbtnFileChoose.setMaximumSize(new java.awt.Dimension(64, 32));
        jbtnFileChoose.setMinimumSize(new java.awt.Dimension(64, 32));
        jbtnFileChoose.setPreferredSize(new java.awt.Dimension(80, 45));
        jbtnFileChoose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jbtnFileChooseActionPerformed();
            }
        });

        GroupLayout jFileChooserPanelLayout = new GroupLayout(jFileChooserPanel);
        jFileChooserPanel.setLayout(jFileChooserPanelLayout);
        jFileChooserPanelLayout.setHorizontalGroup(
            jFileChooserPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jFileChooserPanelLayout.createSequentialGroup()
                .addComponent(jLabel1, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jFileName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jbtnFileChoose, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addGap(120, 120, 120))
        );
        jFileChooserPanelLayout.setVerticalGroup(
            jFileChooserPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addComponent(jbtnFileChoose, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(jFileChooserPanelLayout.createSequentialGroup()
                .addGroup(jFileChooserPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(jFileChooserPanelLayout.createSequentialGroup()
                        .addGap(1, 1, 1)
                        .addComponent(jFileName, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(jLabel1, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        jPanel1.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jPanel1.setPreferredSize(new java.awt.Dimension(430, 400));

        jComboReference.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboReference.setEnabled(false);
        jComboReference.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboReference.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboReference.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboReferenceItemStateChanged();
            }
        });
        jComboReference.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboReferenceFocusGained();
            }
        });

        jComboBarcode.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboBarcode.setEnabled(false);
        jComboBarcode.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboBarcode.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboBarcode.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboBarcodeItemStateChanged();
            }
        });
        jComboBarcode.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboBarcodeFocusGained();
            }
        });

        jComboName.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboName.setEnabled(false);
        jComboName.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboName.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboName.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboNameItemStateChanged();
            }
        });
        jComboName.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboNameFocusGained();
            }
        });

        jComboBuy.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboBuy.setModel(new DefaultComboBoxModel<Object>(new String[] { "" }));
        jComboBuy.setSelectedIndex(-1);
        jComboBuy.setEnabled(false);
        jComboBuy.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboBuy.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboBuy.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboBuyItemStateChanged();
            }
        });
        jComboBuy.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboBuyFocusGained();
            }
        });

        jComboSell.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboSell.setEnabled(false);
        jComboSell.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboSell.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboSell.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboSellItemStateChanged();
            }
        });
        jComboSell.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboSellFocusGained();
            }
        });

        jComboDefaultCategory.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboDefaultCategory.setEnabled(false);
        jComboDefaultCategory.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboDefaultCategory.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboDefaultCategory.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboDefaultCategoryItemStateChanged();
            }
        });
        jComboDefaultCategory.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jComboDefaultCategoryActionPerformed();
            }
        });

        jComboTax.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboTax.setEnabled(false);
        jComboTax.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboTax.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboTaxItemStateChanged();
            }
        });
        jComboTax.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboTaxFocusGained();
            }
        });

        jLabel3.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel3.setText(bundle.getString("label.prodref")); // NOI18N
        jLabel3.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel4.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel4.setText(bundle.getString("label.prodbarcode")); // NOI18N
        jLabel4.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel5.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel5.setText(bundle.getString("label.prodname")); // NOI18N
        jLabel5.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel10.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel10.setText(bundle.getString("label.prodpricebuy")); // NOI18N
        jLabel10.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel11.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel11.setText(bundle.getString("label.prodcategory")); // NOI18N
        jLabel11.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel7.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel7.setText(bundle.getString("label.prodtaxcode")); // NOI18N
        jLabel7.setPreferredSize(new java.awt.Dimension(100, 30));

        jCheckInCatalogue.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jCheckInCatalogue.setEnabled(false);
        jCheckInCatalogue.setMaximumSize(new java.awt.Dimension(30, 30));
        jCheckInCatalogue.setPreferredSize(new java.awt.Dimension(30, 30));

        jLabel8.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel8.setHorizontalAlignment(SwingConstants.LEFT);
        jLabel8.setText(bundle.getString("label.prodincatalog")); // NOI18N
        jLabel8.setPreferredSize(new java.awt.Dimension(100, 30));

        jCheckSellIncTax.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jCheckSellIncTax.setEnabled(false);
        jCheckSellIncTax.setPreferredSize(new java.awt.Dimension(30, 30));

        jLabel12.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel12.setHorizontalAlignment(SwingConstants.LEFT);
        jLabel12.setText(bundle.getString("label.csvsellingintax")); // NOI18N
        jLabel12.setPreferredSize(new java.awt.Dimension(200, 30));

        jComboCategory.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboCategory.setEnabled(false);
        jComboCategory.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboCategory.setName(""); // NOI18N
        jComboCategory.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboCategory.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboCategoryItemStateChanged();
            }
        });
        jComboCategory.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboCategoryFocusGained();
            }
        });

        jLabel20.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel20.setText(bundle.getString("label.prodpricesell")); // NOI18N
        jLabel20.setPreferredSize(new java.awt.Dimension(100, 30));

        jImport.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jImport.setText(bundle.getString("label.csvimpostbtn")); // NOI18N
        jImport.setEnabled(false);
        jImport.setPreferredSize(new java.awt.Dimension(110, 45));
        jImport.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jImportActionPerformed();
            }
        });

        jLabel6.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel6.setText(bundle.getString("label.proddefaultcategory")); // NOI18N
        jLabel6.setPreferredSize(new java.awt.Dimension(100, 30));

        jbtnReset.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jbtnReset.setText(bundle.getString("button.reset")); // NOI18N
        jbtnReset.setPreferredSize(new java.awt.Dimension(110, 45));
        jbtnReset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jbtnResetActionPerformed();
            }
        });

        jComboSupplier.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboSupplier.setEnabled(false);
        jComboSupplier.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboSupplier.setName(""); // NOI18N
        jComboSupplier.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboSupplier.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboSupplierItemStateChanged();
            }
        });
        jComboSupplier.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                jComboSupplierFocusGained();
            }
        });
        jComboSupplier.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jComboSupplierActionPerformed();
            }
        });

        jLabel21.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel21.setText(bundle.getString("label.suppliername")); // NOI18N
        jLabel21.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel22.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel22.setText(bundle.getString("label.proddefaultsupplier")); // NOI18N
        jLabel22.setPreferredSize(new java.awt.Dimension(100, 30));

        jComboDefaultSupplier.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboDefaultSupplier.setEnabled(false);
        jComboDefaultSupplier.setMinimumSize(new java.awt.Dimension(32, 25));
        jComboDefaultSupplier.setPreferredSize(new java.awt.Dimension(300, 30));
        jComboDefaultSupplier.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jComboDefaultSupplierItemStateChanged();
            }
        });
        jComboDefaultSupplier.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jComboDefaultSupplierActionPerformed();
            }
        });

        GroupLayout jPanel1Layout = new GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel8, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jCheckInCatalogue, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(59, 59, 59)
                                .addComponent(jCheckSellIncTax, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel12, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                            .addGroup(GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                                .addComponent(jbtnReset, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jImport, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(93, 93, 93))))
                    .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(jComboTax, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                        .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel4, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jComboBarcode, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jComboReference, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jComboName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel10, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jComboBuy, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel20, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jComboSell, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jComboDefaultCategory, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel11, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jComboCategory, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel21, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jComboSupplier, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel22, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jComboDefaultSupplier, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(2, 2, 2)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboReference, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboBarcode, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboBuy, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel10, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboSell, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel20, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboTax, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel11, GroupLayout.Alignment.TRAILING, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboCategory, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboDefaultCategory, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel21, GroupLayout.Alignment.TRAILING, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboSupplier, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboDefaultSupplier, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel22, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel12, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jCheckSellIncTax, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                        .addComponent(jLabel8, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addComponent(jCheckInCatalogue, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jImport, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jbtnReset, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jLabel17.setFont(new java.awt.Font("Arial", 0, 10)); // NOI18N
        jLabel17.setText("....\n");

        jLabel18.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel18.setText(bundle.getString("label.csvdelimit")); // NOI18N
        jLabel18.setPreferredSize(new java.awt.Dimension(100, 30));

        jHeaderRead.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jHeaderRead.setText(bundle.getString("label.csvread")); // NOI18N
        jHeaderRead.setEnabled(false);
        jHeaderRead.setPreferredSize(new java.awt.Dimension(110, 45));
        jHeaderRead.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jHeaderReadActionPerformed();
            }
        });

        jPanelStatus.setBorder(BorderFactory.createTitledBorder(new javax.swing.border.LineBorder(new java.awt.Color(153, 153, 153), 1, true), bundle.getString("title.CSVImport"), javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Arial", 1, 14), new java.awt.Color(102, 102, 102))); // NOI18N

        jLabel9.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel9.setText(bundle.getString("label.csvrecordsfound")); // NOI18N
        jLabel9.setPreferredSize(new java.awt.Dimension(150, 30));

        jLabel14.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel14.setText(bundle.getString("label.csvnewproducts")); // NOI18N
        jLabel14.setMaximumSize(new java.awt.Dimension(77, 14));
        jLabel14.setMinimumSize(new java.awt.Dimension(77, 14));
        jLabel14.setPreferredSize(new java.awt.Dimension(150, 30));

        jLabel16.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel16.setText(bundle.getString("label.csvchanged")); // NOI18N
        jLabel16.setPreferredSize(new java.awt.Dimension(150, 30));

        jTextUpdates.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextUpdates.setText(bundle.getString("label.csvpriceupdated")); // NOI18N
        jTextUpdates.setPreferredSize(new java.awt.Dimension(150, 30));

        jLabel2.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel2.setText(bundle.getString("label.csvmissing")); // NOI18N
        jLabel2.setPreferredSize(new java.awt.Dimension(150, 30));

        jLabel15.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel15.setText(bundle.getString("label.csvbad")); // NOI18N
        jLabel15.setPreferredSize(new java.awt.Dimension(150, 30));

        jLabel13.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel13.setText(bundle.getString("label.csvnotchanged")); // NOI18N
        jLabel13.setPreferredSize(new java.awt.Dimension(150, 30));

        jTextRecords.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextRecords.setForeground(new java.awt.Color(102, 102, 102));
        jTextRecords.setHorizontalAlignment(JTextField.RIGHT);
        jTextRecords.setBorder(null);
        jTextRecords.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextRecords.setEnabled(false);
        jTextRecords.setPreferredSize(new java.awt.Dimension(100, 30));

        jTextNew.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextNew.setForeground(new java.awt.Color(102, 102, 102));
        jTextNew.setHorizontalAlignment(JTextField.RIGHT);
        jTextNew.setBorder(null);
        jTextNew.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextNew.setEnabled(false);
        jTextNew.setPreferredSize(new java.awt.Dimension(100, 30));

        jTextInvalid.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextInvalid.setForeground(new java.awt.Color(102, 102, 102));
        jTextInvalid.setHorizontalAlignment(JTextField.RIGHT);
        jTextInvalid.setBorder(null);
        jTextInvalid.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextInvalid.setEnabled(false);
        jTextInvalid.setPreferredSize(new java.awt.Dimension(100, 30));

        jTextUpdate.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextUpdate.setForeground(new java.awt.Color(102, 102, 102));
        jTextUpdate.setHorizontalAlignment(JTextField.RIGHT);
        jTextUpdate.setBorder(null);
        jTextUpdate.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextUpdate.setEnabled(false);
        jTextUpdate.setPreferredSize(new java.awt.Dimension(100, 30));

        jTextMissing.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextMissing.setForeground(new java.awt.Color(102, 102, 102));
        jTextMissing.setHorizontalAlignment(JTextField.RIGHT);
        jTextMissing.setBorder(null);
        jTextMissing.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextMissing.setEnabled(false);
        jTextMissing.setPreferredSize(new java.awt.Dimension(100, 30));

        jTextBadPrice.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextBadPrice.setForeground(new java.awt.Color(255, 0, 204));
        jTextBadPrice.setHorizontalAlignment(JTextField.RIGHT);
        jTextBadPrice.setBorder(null);
        jTextBadPrice.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextBadPrice.setEnabled(false);
        jTextBadPrice.setPreferredSize(new java.awt.Dimension(100, 30));

        jTextNoChange.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextNoChange.setForeground(new java.awt.Color(102, 102, 102));
        jTextNoChange.setHorizontalAlignment(JTextField.RIGHT);
        jTextNoChange.setBorder(null);
        jTextNoChange.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextNoChange.setEnabled(false);
        jTextNoChange.setPreferredSize(new java.awt.Dimension(100, 30));

        jLabel19.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel19.setText(bundle.getString("label.csvbadcats")); // NOI18N
        jLabel19.setPreferredSize(new java.awt.Dimension(150, 30));

        jTextBadCats.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTextBadCats.setForeground(new java.awt.Color(255, 0, 204));
        jTextBadCats.setHorizontalAlignment(JTextField.RIGHT);
        jTextBadCats.setBorder(null);
        jTextBadCats.setDisabledTextColor(new java.awt.Color(0, 0, 0));
        jTextBadCats.setEnabled(false);
        jTextBadCats.setPreferredSize(new java.awt.Dimension(100, 30));

        GroupLayout jPanelStatusLayout = new GroupLayout(jPanelStatus);
        jPanelStatus.setLayout(jPanelStatusLayout);
        jPanelStatusLayout.setHorizontalGroup(
            jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanelStatusLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(jPanelStatusLayout.createSequentialGroup()
                        .addComponent(jLabel9, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTextRecords, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanelStatusLayout.createSequentialGroup()
                        .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.TRAILING, false)
                            .addComponent(jLabel19, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel13, GroupLayout.Alignment.LEADING, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel16, GroupLayout.Alignment.LEADING, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextUpdates, GroupLayout.Alignment.LEADING, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel2, GroupLayout.Alignment.LEADING, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel15, GroupLayout.Alignment.LEADING, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel14, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                            .addComponent(jTextBadCats, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextNew, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextInvalid, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextUpdate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextMissing, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextBadPrice, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextNoChange, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))))
                .addContainerGap())
        );
        jPanelStatusLayout.setVerticalGroup(
            jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanelStatusLayout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel9, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextRecords, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel14, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextNew, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel16, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextInvalid, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextUpdates, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextUpdate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextMissing, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel15, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextBadPrice, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel13, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextNoChange, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanelStatusLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel19, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextBadCats, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );

        jComboSeparator.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jComboSeparator.setPreferredSize(new java.awt.Dimension(50, 45));

        importProgressBar.setFont(new java.awt.Font("Arial", 0, 13)); // NOI18N
        importProgressBar.setPreferredSize(new java.awt.Dimension(240, 45));

        jLblImportNotice.setBackground(new java.awt.Color(255, 255, 255));
        jLblImportNotice.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLblImportNotice.setForeground(new java.awt.Color(102, 102, 102));
        jLblImportNotice.setHorizontalAlignment(SwingConstants.CENTER);
        jLblImportNotice.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/refundit.png"))); // NOI18N
        jLblImportNotice.setText(bundle.getString("label.importnotice")); // NOI18N
        jLblImportNotice.setOpaque(true);
        jLblImportNotice.setPreferredSize(new java.awt.Dimension(150, 37));

        jCBiso.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jCBiso.setModel(new DefaultComboBoxModel<>(new String[] { "ISO-8859-1", "ISO-8859-2", "ISO-8859-3", "ISO-8859-4", "ISO-8859-5", "ISO-8859-6", "ISO-8859-7", "ISO-8859-8", "ISO-8859-9", "ISO-8859-10", "UTF-8", "UTF-16", " " }));
        jCBiso.setToolTipText(bundle.getString("tooltip.import.cbiso")); // NOI18N
        jCBiso.setPreferredSize(new java.awt.Dimension(125, 45));

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(jLabel17))
                    .addComponent(jFileChooserPanel, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                            .addComponent(jPanel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel18, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jComboSeparator, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(jCBiso, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(12, 12, 12)
                                .addComponent(jHeaderRead, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                            .addComponent(jPanelStatus, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(importProgressBar, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jLblImportNotice, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jLabel17)
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jFileChooserPanel, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(jCBiso, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jComboSeparator, GroupLayout.DEFAULT_SIZE, 46, Short.MAX_VALUE)
                    .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel18, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addComponent(jHeaderRead, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addComponent(importProgressBar, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jPanelStatus, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLblImportNotice, GroupLayout.PREFERRED_SIZE, 70, GroupLayout.PREFERRED_SIZE))
                    .addComponent(jPanel1, GroupLayout.PREFERRED_SIZE, 461, GroupLayout.PREFERRED_SIZE))
                .addGap(78, 78, 78))
        );

        setName("kriolos:imports:product-csv-import");
        jFileName.setName("kriolos:imports:product-file-name");
        jbtnFileChoose.setName("kriolos:imports:product-choose-file-button");
        jHeaderRead.setName("kriolos:imports:product-read-button");
        jImport.setName("kriolos:imports:product-import-button");
        jbtnReset.setName("kriolos:imports:product-reset-button");
        importProgressBar.setName("kriolos:imports:product-progress");
    }

    private void jHeaderReadActionPerformed() {//GEN-FIRST:event_jHeaderReadActionPerformed
        try {
            GetheadersFromFile(jFileName.getText());
            importProgressBar.setString("Source file Header OK");
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING, null, ex);
            importProgressBar.setString("Source file Header error!");
        }
    }//GEN-LAST:event_jHeaderReadActionPerformed

    private void jImportActionPerformed() {//GEN-FIRST:event_jImportActionPerformed

        jImport.setEnabled(false);

        workProcess work = new workProcess();
        Thread thread2 = new Thread(work);
        thread2.start();

    }//GEN-LAST:event_jImportActionPerformed

    private void jFileNameActionPerformed() {//GEN-FIRST:event_jFileNameActionPerformed
        jImport.setEnabled(false);
        jHeaderRead.setEnabled(true);
    }//GEN-LAST:event_jFileNameActionPerformed

    private void jbtnFileChooseActionPerformed() {//GEN-FIRST:event_jbtnFileChooseActionPerformed
        resetFields();
        setWorker();

        JFileChooser chooser = new JFileChooser(last_folder == null ? "C:\\" : last_folder);
        FileNameExtensionFilter filter = new FileNameExtensionFilter("csv files", "csv");
        chooser.setFileFilter(filter);
        chooser.showOpenDialog(null);
        File csvFile = chooser.getSelectedFile();

        if (csvFile == null) {
            return;
        }

        File current_folder = chooser.getCurrentDirectory();

        if (last_folder == null || !last_folder.equals(current_folder.getAbsolutePath())) {
          last_folder = current_folder.getAbsolutePath();
          //TODO save latest directory CSVConfig.setProperty("CSV.last_folder", last_folder);
        }

        String csv = csvFile.getName();
        if (!csv.trim().equals("")) {
            csvFileName = csvFile.getAbsolutePath();
            jFileName.setText(csvFileName);
        }
    }//GEN-LAST:event_jbtnFileChooseActionPerformed

    private void jComboCategoryFocusGained() {//GEN-FIRST:event_jComboCategoryFocusGained
        jComboCategory.removeAllItems();
        int i = 1;
        jComboCategory.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {
                jComboCategory.addItem(Headers.get(i));
            }
            ++i;
        }
        jComboCategory.addItem(category_default);
    }//GEN-LAST:event_jComboCategoryFocusGained

    private void jComboCategoryItemStateChanged() {//GEN-FIRST:event_jComboCategoryItemStateChanged

        if (jComboCategory.getSelectedItem() == "[ USE DEFAULT CATEGORY ]") {
            m_CategoryModel = new ComboBoxValModel<>(taxCategoryInfos);
            jComboDefaultCategory.setModel(m_CategoryModel);
        } else {
            m_CategoryModel = new ComboBoxValModel<>(taxCategoryInfos);
            m_CategoryModel.add(reject_bad_category);
            jComboDefaultCategory.setModel(m_CategoryModel);
        }
        checkFieldMapping();
    }//GEN-LAST:event_jComboCategoryItemStateChanged

    private void jComboDefaultCategoryActionPerformed() {//GEN-FIRST:event_jComboDefaultCategoryActionPerformed
        checkFieldMapping();
    }//GEN-LAST:event_jComboDefaultCategoryActionPerformed

    private void jComboDefaultCategoryItemStateChanged() {//GEN-FIRST:event_jComboDefaultCategoryItemStateChanged
        // TODO add your handling code here:
    }//GEN-LAST:event_jComboDefaultCategoryItemStateChanged

    private void jComboSellFocusGained() {//GEN-FIRST:event_jComboSellFocusGained
        jComboSell.removeAllItems();
        int i = 1;
        jComboSell.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {

                jComboSell.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboSellFocusGained

    private void jComboSellItemStateChanged() {//GEN-FIRST:event_jComboSellItemStateChanged
        checkFieldMapping();
    }//GEN-LAST:event_jComboSellItemStateChanged

    private void jComboBuyFocusGained() {//GEN-FIRST:event_jComboBuyFocusGained
        jComboBuy.removeAllItems();
        int i = 1;
        jComboBuy.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {
                jComboBuy.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboBuyFocusGained

    private void jComboBuyItemStateChanged() {//GEN-FIRST:event_jComboBuyItemStateChanged
        checkFieldMapping();
    }//GEN-LAST:event_jComboBuyItemStateChanged

    private void jComboNameFocusGained() {//GEN-FIRST:event_jComboNameFocusGained
        jComboName.removeAllItems();
        int i = 1;
        jComboName.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {
                jComboName.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboNameFocusGained

    private void jComboNameItemStateChanged() {//GEN-FIRST:event_jComboNameItemStateChanged
        checkFieldMapping();
    }//GEN-LAST:event_jComboNameItemStateChanged

    private void jComboBarcodeFocusGained() {//GEN-FIRST:event_jComboBarcodeFocusGained
        jComboBarcode.removeAllItems();
        int i = 1;
        jComboBarcode.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {
                jComboBarcode.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboBarcodeFocusGained

    private void jComboBarcodeItemStateChanged() {//GEN-FIRST:event_jComboBarcodeItemStateChanged
        checkFieldMapping();
    }//GEN-LAST:event_jComboBarcodeItemStateChanged

    private void jComboReferenceFocusGained() {//GEN-FIRST:event_jComboReferenceFocusGained
        jComboReference.removeAllItems();
        int i = 1;
        jComboReference.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {
                jComboReference.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboReferenceFocusGained

    private void jComboReferenceItemStateChanged() {//GEN-FIRST:event_jComboReferenceItemStateChanged
        checkFieldMapping();
    }//GEN-LAST:event_jComboReferenceItemStateChanged

    private void jbtnResetActionPerformed() {//GEN-FIRST:event_jbtnResetActionPerformed
        resetFields();
        progress = -1;
        importProgressBar.setString("Waiting...");
    }//GEN-LAST:event_jbtnResetActionPerformed

    private void jComboTaxFocusGained() {//GEN-FIRST:event_jComboTaxFocusGained
        jComboTax.removeAllItems();
        int i = 1;
        jComboTax.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboSupplier.getSelectedItem())) {
                jComboTax.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboTaxFocusGained

    private void jComboTaxItemStateChanged() {//GEN-FIRST:event_jComboTaxItemStateChanged
        checkFieldMapping();
    }//GEN-LAST:event_jComboTaxItemStateChanged

    private void jComboSupplierItemStateChanged() {//GEN-FIRST:event_jComboSupplierItemStateChanged

        try {
            if (jComboSupplier.getSelectedItem() == "[ USE DEFAULT SUPPLIER ]") {
                m_SupplierModel = new ComboBoxValModel<>(m_sentsupp.list());
                jComboDefaultSupplier.setModel(m_SupplierModel);
            } else {
                m_SupplierModel = new ComboBoxValModel<>(m_sentsupp.list());
                m_SupplierModel.add(reject_bad_supplier);
                jComboDefaultSupplier.setModel(m_SupplierModel);
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, null, ex);
        }
        checkFieldMapping();
    }//GEN-LAST:event_jComboSupplierItemStateChanged

    private void jComboSupplierFocusGained() {//GEN-FIRST:event_jComboSupplierFocusGained
        jComboSupplier.removeAllItems();
        int i = 1;
        jComboSupplier.addItem("");
        while (i < Headers.size()) {
            if ((Headers.get(i) != jComboCategory.getSelectedItem())
                    & (Headers.get(i) != jComboReference.getSelectedItem())
                    & (Headers.get(i) != jComboBarcode.getSelectedItem())
                    & (Headers.get(i) != jComboName.getSelectedItem())
                    & (Headers.get(i) != jComboBuy.getSelectedItem())
                    & (Headers.get(i) != jComboSell.getSelectedItem())
                    & (Headers.get(i) != jComboTax.getSelectedItem())) {

                jComboSupplier.addItem(Headers.get(i));
            }
            ++i;
        }
    }//GEN-LAST:event_jComboSupplierFocusGained

    private void jComboDefaultSupplierItemStateChanged() {//GEN-FIRST:event_jComboDefaultSupplierItemStateChanged
        // TODO add your handling code here:
    }//GEN-LAST:event_jComboDefaultSupplierItemStateChanged

    private void jComboDefaultSupplierActionPerformed() {//GEN-FIRST:event_jComboDefaultSupplierActionPerformed
        checkFieldMapping();
    }//GEN-LAST:event_jComboDefaultSupplierActionPerformed

    private void jComboSupplierActionPerformed() {//GEN-FIRST:event_jComboSupplierActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jComboSupplierActionPerformed

    JTextField getFileNameField() {
        return jFileName;
    }

    JButton getReadButton() {
        return jHeaderRead;
    }

    JButton getImportButton() {
        return jImport;
    }

    JButton getResetButton() {
        return jbtnReset;
    }

    JProgressBar getProgressBar() {
        return importProgressBar;
    }

    private JProgressBar importProgressBar;
    private JComboBox<String> jCBiso;
    private JCheckBox jCheckInCatalogue;
    private JCheckBox jCheckSellIncTax;
    private JComboBox<Object> jComboBarcode;
    private JComboBox<Object> jComboBuy;
    private JComboBox<Object> jComboCategory;
    private JComboBox<Object> jComboDefaultCategory;
    private JComboBox<Object> jComboDefaultSupplier;
    private JComboBox<Object> jComboName;
    private JComboBox<Object> jComboReference;
    private JComboBox<Object> jComboSell;
    private JComboBox<Object> jComboSeparator;
    private JComboBox<Object> jComboSupplier;
    private JComboBox<Object> jComboTax;
    private JPanel jFileChooserPanel;
    private JTextField jFileName;
    private JButton jHeaderRead;
    private JButton jImport;
    private JLabel jLabel1;
    private JLabel jLabel10;
    private JLabel jLabel11;
    private JLabel jLabel12;
    private JLabel jLabel13;
    private JLabel jLabel14;
    private JLabel jLabel15;
    private JLabel jLabel16;
    private JLabel jLabel17;
    private JLabel jLabel18;
    private JLabel jLabel19;
    private JLabel jLabel2;
    private JLabel jLabel20;
    private JLabel jLabel21;
    private JLabel jLabel22;
    private JLabel jLabel3;
    private JLabel jLabel4;
    private JLabel jLabel5;
    private JLabel jLabel6;
    private JLabel jLabel7;
    private JLabel jLabel8;
    private JLabel jLabel9;
    private JLabel jLblImportNotice;
    private JPanel jPanel1;
    private JPanel jPanelStatus;
    private JTextField jTextBadCats;
    private JTextField jTextBadPrice;
    private JTextField jTextInvalid;
    private JTextField jTextMissing;
    private JTextField jTextNew;
    private JTextField jTextNoChange;
    private JTextField jTextRecords;
    private JTextField jTextUpdate;
    private JLabel jTextUpdates;
    private JButton jbtnFileChoose;
    private JButton jbtnReset;
    public CatalogService getCatalogService() {
        return catalogService;
    }

    @Deprecated
    public DataLogicPIM getDataLogicPIM() {
        return dataLogicPIM;
    }
}
