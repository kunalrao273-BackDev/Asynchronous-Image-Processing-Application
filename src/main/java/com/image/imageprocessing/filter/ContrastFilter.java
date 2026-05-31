package com.image.imageprocessing.filter;

import java.awt.image.BufferedImage;

public class ContrastFilter implements ImageFilter {
    private final int brightness;  // range: -255 to +255
    private final double contrast; // range: 0.0 (no contrast) to 3.0 (high contrast)

    public ContrastFilter(int brightness, double contrast) {
        this.brightness = brightness;
        this.contrast = contrast;
    }

    @Override
    public BufferedImage filter(BufferedImage input) {
        int w = input.getWidth();
        int h = input.getHeight();
        BufferedImage output = new BufferedImage(w, h, input.getType());

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = input.getRGB(x, y);

                int a = (rgb >> 24) & 0xff;
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;

                // Apply brightness
                r = r + brightness;
                g = g + brightness;
                b = b + brightness;

                // Apply contrast
                r = (int)(((r - 128) * contrast) + 128);
                g = (int)(((g - 128) * contrast) + 128);
                b = (int)(((b - 128) * contrast) + 128);

                // Clamp values (0–255)
                r = Math.min(255, Math.max(0, r));
                g = Math.min(255, Math.max(0, g));
                b = Math.min(255, Math.max(0, b));

                int newRgb = (a << 24) | (r << 16) | (g << 8) | b;
                output.setRGB(x, y, newRgb);
            }
        }

        return output;
    }
}