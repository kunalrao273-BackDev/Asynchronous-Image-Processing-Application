package com.image.imageprocessing.filter;

import java.awt.image.BufferedImage;

public class BlurFilter {

    // Simple Box Blur (3x3)
    public static BufferedImage apply(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();

        BufferedImage out = new BufferedImage(w, h, src.getType());

        int radius = 1; // 3x3 blur

        for (int y = radius; y < h - radius; y++) {
            for (int x = radius; x < w - radius; x++) {

                int sumR = 0, sumG = 0, sumB = 0;

                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        int rgb = src.getRGB(x + dx, y + dy);
                        sumR += (rgb >> 16) & 255;
                        sumG += (rgb >> 8) & 255;
                        sumB += rgb & 255;
                    }
                }

                int r = sumR / 9;
                int g = sumG / 9;
                int b = sumB / 9;

                int a = (src.getRGB(x, y) >> 24) & 255;

                out.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }

        return out;
    }
}