package com.image.imageprocessing.filter;

import java.awt.image.BufferedImage;

public class SharpnessFilter {

    public static BufferedImage apply(BufferedImage img) {

        int[][] kernel = {
                { 0, -1,  0},
                {-1,  5, -1},
                { 0, -1,  0}
        };

        int width = img.getWidth();
        int height = img.getHeight();

        BufferedImage output = new BufferedImage(width, height, img.getType());

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {

                int r = 0, g = 0, b = 0;

                for (int ky = -1; ky <= 1; ky++) {
                    for (int kx = -1; kx <= 1; kx++) {

                        int rgb = img.getRGB(x + kx, y + ky);

                        int rr = (rgb >> 16) & 255;
                        int gg = (rgb >> 8) & 255;
                        int bb = rgb & 255;

                        int weight = kernel[ky + 1][kx + 1];

                        r += rr * weight;
                        g += gg * weight;
                        b += bb * weight;
                    }
                }

                r = clamp(r);
                g = clamp(g);
                b = clamp(b);

                int newRgb = (255 << 24) | (r << 16) | (g << 8) | b;
                output.setRGB(x, y, newRgb);
            }
        }

        return output;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}