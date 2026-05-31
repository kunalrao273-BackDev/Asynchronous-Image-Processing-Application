package com.image.imageprocessing.filter;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class RotateFilter implements ImageFilter {
    private final double angle; // degrees

    public RotateFilter(double angle) {
        this.angle = angle;
    }

    @Override
    public BufferedImage filter(BufferedImage input) {
        double rads = Math.toRadians(angle);
        double sin = Math.abs(Math.sin(rads));
        double cos = Math.abs(Math.cos(rads));
        int w = input.getWidth();
        int h = input.getHeight();
        int newWidth = (int) Math.floor(w * cos + h * sin);
        int newHeight = (int) Math.floor(h * cos + w * sin);

        BufferedImage output = new BufferedImage(newWidth, newHeight, input.getType());
        Graphics2D g2d = output.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        AffineTransform at = new AffineTransform();
        at.translate((newWidth - w) / 2.0, (newHeight - h) / 2.0);
        at.rotate(rads, w / 2.0, h / 2.0);
        g2d.drawRenderedImage(input, at);
        g2d.dispose();

        return output;
    }
}