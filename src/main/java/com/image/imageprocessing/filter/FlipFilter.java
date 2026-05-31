package com.image.imageprocessing.filter;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class FlipFilter implements ImageFilter {
    public enum FlipType { HORIZONTAL, VERTICAL }

    private final FlipType type;

    public FlipFilter(FlipType type) {
        this.type = type;
    }

    @Override
    public BufferedImage filter(BufferedImage input) {
        int w = input.getWidth();
        int h = input.getHeight();
        BufferedImage output = new BufferedImage(w, h, input.getType());
        Graphics2D g2d = output.createGraphics();

        AffineTransform tx;
        if (type == FlipType.HORIZONTAL) {
            tx = AffineTransform.getScaleInstance(-1, 1);
            tx.translate(-w, 0);
        } else { // VERTICAL
            tx = AffineTransform.getScaleInstance(1, -1);
            tx.translate(0, -h);
        }

        g2d.drawImage(input, tx, null);
        g2d.dispose();
        return output;
    }
}