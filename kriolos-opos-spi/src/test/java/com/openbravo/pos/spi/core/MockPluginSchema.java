package com.openbravo.pos.spi.core;

import com.openbravo.pos.spi.annotation.PropertyDefinition;

/**
 * Static metadata configuration schema container simulating third-party extensions.
 *
 * @author KriolOS POS
 * @since 1.0.0
 */
@PropertyDefinition(
    key = "mock.test.setting",
    label = "Mock Setting Label",
    i18nLabelKey = "label.mock.test.setting",
    description = "A testing property definition block",
    type = "SECRET",
    required = true
)
class MockPluginSchema {
    /** Unique fully-qualified identification signature for the test driver instance boundary */
    public static final String MOCK_ID = "org.kriolos.pos.mock.test.plugin";

    private MockPluginSchema() {}
}
