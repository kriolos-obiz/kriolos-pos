package com.openbravo.pos.printer.screen;

import com.openbravo.pos.spi.hardware.display.DeviceDisplay;

import java.awt.image.BufferedImage;
import javax.swing.JPanel;

public interface DeviceDisplayAdvance extends DeviceDisplay {

    int PRODUCT_IMAGE = 1;
    int TICKETLINES = 2;
    int AD_IMAGE = 4;

    boolean hasFeature(int paramInt);

    boolean setProductImage(BufferedImage paramBufferedImage);

    boolean setTicketLines(JPanel paramJTicketLines);
    
    void setTitle(String title);
    
    void setCustomerImage(BufferedImage customerImage);
}
