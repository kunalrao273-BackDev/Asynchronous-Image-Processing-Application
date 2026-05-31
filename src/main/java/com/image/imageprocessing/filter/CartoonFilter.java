
package com.image.imageprocessing.filter;

import java.awt.image.BufferedImage;
import java.awt.Color;

public class CartoonFilter {

    public static BufferedImage apply(BufferedImage input) {
        int width = input.getWidth();
        int height = input.getHeight();
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                Color c = new Color(input.getRGB(x, y));

                int gray = (c.getRed() + c.getGreen() + c.getBlue()) / 3;

                int edge = Math.abs(gray - new Color(input.getRGB(x + 1, y)).getRed())
                        + Math.abs(gray - new Color(input.getRGB(x, y + 1)).getRed());

                if (edge > 60) {
                    output.setRGB(x, y, Color.BLACK.getRGB());
                } else {
                    int r = (c.getRed() / 64) * 64;
                    int g = (c.getGreen() / 64) * 64;
                    int b = (c.getBlue() / 64) * 64;
                    output.setRGB(x, y, new Color(r, g, b).getRGB());
                }
            }
        }

        return output;
    }
}

