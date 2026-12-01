package com.openbravo.pos.reports;

import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Headless Swing unit tests for the 8 {@code JParams*} report parameter panels.
 */
class ReportsParamsPanelsTest {

    @Test
    void allReportParamsPanelsAnchorRule72Urns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JParamsComposed composed = new JParamsComposed();
            assertEquals("kriolos:reports:params-composed", composed.getName());

            JParamsCustomer customer = new JParamsCustomer();
            assertEquals("kriolos:reports:params-customer", customer.getName());
            assertEquals("kriolos:reports:params-customer:field", customer.getCustomerField().getName());
            assertEquals("kriolos:reports:params-customer:btn-customer", customer.getCustomerButton().getName());

            JParamsDatesInterval datesInterval = new JParamsDatesInterval();
            assertEquals("kriolos:reports:params-dates-interval", datesInterval.getName());
            assertEquals("kriolos:reports:params-dates-interval:start-date", datesInterval.getStartDateField().getName());
            assertEquals("kriolos:reports:params-dates-interval:end-date", datesInterval.getEndDateField().getName());
            assertEquals("kriolos:reports:params-dates-interval:btn-start-date", datesInterval.getStartDateButton().getName());
            assertEquals("kriolos:reports:params-dates-interval:btn-end-date", datesInterval.getEndDateButton().getName());

            JParamsLocation location = new JParamsLocation();
            assertEquals("kriolos:reports:params-location", location.getName());
            assertEquals("kriolos:reports:params-location:combo", location.getLocationComboBox().getName());

            JParamsReason reason = new JParamsReason();
            assertEquals("kriolos:reports:params-reason", reason.getName());
            assertEquals("kriolos:reports:params-reason:combo", reason.getReasonComboBox().getName());

            JParamsSuppliers suppliers = new JParamsSuppliers();
            assertEquals("kriolos:reports:params-suppliers", suppliers.getName());
            assertEquals("kriolos:reports:params-suppliers:field", suppliers.getSupplierField().getName());
            assertEquals("kriolos:reports:params-suppliers:btn-supplier", suppliers.getSupplierButton().getName());

            JParamsText text = new JParamsText("Name");
            assertEquals("kriolos:reports:params-text", text.getName());
            assertEquals("kriolos:reports:params-text:label", text.getFieldLabel().getName());
            assertEquals("kriolos:reports:params-text:field", text.getTextField().getName());
            assertNotNull(text.getFieldLabel().getText());

            JParamsUser user = new JParamsUser();
            assertEquals("kriolos:reports:params-user", user.getName());
            assertEquals("kriolos:reports:params-user:field", user.getUserField().getName());
            assertEquals("kriolos:reports:params-user:btn-user", user.getUserButton().getName());
        });
    }
}
