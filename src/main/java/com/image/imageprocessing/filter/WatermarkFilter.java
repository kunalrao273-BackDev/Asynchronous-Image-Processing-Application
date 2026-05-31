package com.image.imageprocessing.filter;

import java.awt.*;
import java.awt.image.BufferedImage;

public class WatermarkFilter {

    public static BufferedImage apply(BufferedImage img) {

        BufferedImage output = new BufferedImage(
                img.getWidth(),
                img.getHeight(),
                img.getType()
        );

        Graphics2D g = output.createGraphics();

        g.drawImage(img, 0, 0, null);

       // g.setFont(new Font("Arial", Font.BOLD, 30));
        int fontSize = Math.max(12, img.getWidth() / 25);
        g.setFont(new Font("Arial", Font.BOLD, fontSize));
        g.setColor(new Color(255, 255, 255, 128)); // semi-transparent white

        String watermark = "© Async Processor";

        FontMetrics fm = g.getFontMetrics();
       // int x = img.getWidth() - fm.stringWidth(watermark) - 20;
        // int y = img.getHeight() - 20;

        int margin = 10;
        int x = img.getWidth() - fm.stringWidth(watermark) - margin;
        x = Math.max(5, x);
        int y = img.getHeight() - margin;

        g.drawString(watermark, x, y);

        g.dispose();

        return output;
    }
}