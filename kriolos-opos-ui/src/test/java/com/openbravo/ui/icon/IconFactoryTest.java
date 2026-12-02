package com.openbravo.ui.icon;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import javax.swing.Icon;
import javax.swing.JLabel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link IconFactory}, {@link IconKey}, {@link SvgIcon}, and {@link IconPalette}.
 *
 * @author KriolOS
 * @since 1.0.0
 */
class IconFactoryTest {

    @Test
    @DisplayName("getIcon resolves vector SVG with requested dimensions")
    void testGetIconByIconKey() {
        Icon icon = IconFactory.getIcon(IconKey.CUSTOMER, 32);
        assertNotNull(icon, "Icon should not be null");
        assertEquals(32, icon.getIconWidth());
        assertEquals(32, icon.getIconHeight());
    }

    @Test
    @DisplayName("getIcon resolves by literal glyph name")
    void testGetIconByLiteralName() {
        Icon icon = IconFactory.getIcon("user", 24);
        assertNotNull(icon, "Literal 'user' icon should resolve");
        assertEquals(24, icon.getIconWidth());
        assertEquals(24, icon.getIconHeight());
    }

    @Test
    @DisplayName("getIcon supports explicit color tinting")
    void testGetIconWithColor() {
        Icon icon = IconFactory.getIcon(IconKey.DELETE, 24, IconPalette.DANGER);
        assertNotNull(icon);
        assertEquals(24, icon.getIconWidth());
        assertEquals(24, icon.getIconHeight());
    }

    @Test
    @DisplayName("getIconByLegacyPath transparently maps legacy PNG paths to modern icons")
    void testGetIconByLegacyPath() {
        Icon icon = IconFactory.getIconByLegacyPath("/com/openbravo/images/customer_sml.png", 24);
        assertNotNull(icon);
        assertEquals(24, icon.getIconWidth());
        assertEquals(24, icon.getIconHeight());
    }

    @Test
    @DisplayName("getIcon handles null or unknown keys safely with empty icon fallback")
    void testGetIconUnknownFallback() {
        Icon icon = IconFactory.getIcon((IconKey) null, 24);
        assertNotNull(icon);
        assertEquals(24, icon.getIconWidth());
        assertEquals(24, icon.getIconHeight());

        Icon unknown = IconFactory.getIcon("non_existent_glyph_xyz", 16);
        assertNotNull(unknown);
        assertEquals(16, unknown.getIconWidth());
    }

    @Test
    @DisplayName("PosIcon delegates smoothly to IconFactory")
    void testPosIconDelegation() {
        Icon icon = PosIcon.PAY.asIcon(28, IconPalette.SUCCESS);
        assertNotNull(icon);
        assertEquals(28, icon.getIconWidth());
        assertEquals(28, icon.getIconHeight());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "arrow-down", "arrow-left", "arrow-right", "arrow-up",
        "check", "clipboard-list", "clock", "credit-card",
        "gear", "lock", "minus", "pause-circle",
        "pencil", "plus", "printer", "rotate-ccw",
        "search", "tag", "trash", "user"
    })
    @DisplayName("All SVG assets avoid currentColor and render cleanly without SVGUniverse warnings (KP-241)")
    void testAllSvgAssetsRenderWithoutCurrentColorWarnings(String glyphName) throws Exception {
        String resourcePath = "com/openbravo/images/svg/" + glyphName + ".svg";
        try (InputStream is = SvgIcon.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing SVG resource: " + resourcePath);
            String svgXml = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(svgXml.toLowerCase().contains("currentcolor"),
                    resourcePath + " must not contain unsupported svgSalamander 'currentColor' keyword");
        }

        Logger svgLogger = Logger.getLogger("com.kitfox.svg");
        List<String> warnings = new ArrayList<>();
        Handler captureHandler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                    warnings.add(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        svgLogger.addHandler(captureHandler);
        try {
            SvgIcon icon = new SvgIcon(resourcePath, 24);
            JLabel label = new JLabel();
            label.setForeground(Color.WHITE);

            BufferedImage img = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            try {
                icon.paintIcon(label, g2, 0, 0);
            } finally {
                g2.dispose();
            }

            assertTrue(warnings.isEmpty(),
                    "SVGUniverse emitted warnings for " + resourcePath + ": " + warnings);
            assertTrue(hasNonTransparentPixel(img),
                    "Rendered SVG must produce visible pixels for " + resourcePath);
        } finally {
            svgLogger.removeHandler(captureHandler);
        }
    }

    @Test
    @DisplayName("Ambient SvgIcon adapts dynamically to component foreground for Light and Dark modes (KP-241)")
    void testAmbientSvgIconAdaptsToComponentForeground() {
        SvgIcon ambient = new SvgIcon("com/openbravo/images/svg/check.svg", 24);

        JLabel darkModeLabel = new JLabel();
        darkModeLabel.setForeground(Color.WHITE);
        BufferedImage darkImg = renderIcon(ambient, darkModeLabel);

        JLabel lightModeLabel = new JLabel();
        lightModeLabel.setForeground(Color.BLACK);
        BufferedImage lightImg = renderIcon(ambient, lightModeLabel);

        assertTrue(hasPixelMatching(darkImg, 255, 255, 255),
                "Ambient icon on Dark Mode component (white foreground) must render white pixels");
        assertTrue(hasPixelMatching(lightImg, 0, 0, 0),
                "Ambient icon on Light Mode component (black foreground) must render black pixels");
    }

    private static BufferedImage renderIcon(Icon icon, JLabel component) {
        BufferedImage img = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            icon.paintIcon(component, g2, 0, 0);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private static boolean hasNonTransparentPixel(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasPixelMatching(BufferedImage img, int r, int g, int b) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha > 128) {
                    int pr = (argb >>> 16) & 0xFF;
                    int pg = (argb >>> 8) & 0xFF;
                    int pb = argb & 0xFF;
                    if (Math.abs(pr - r) <= 10 && Math.abs(pg - g) <= 10 && Math.abs(pb - b) <= 10) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
