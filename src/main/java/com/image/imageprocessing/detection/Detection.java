package com.image.imageprocessing.detection;

import java.awt.Rectangle;

public class Detection {
    public final String label;
    public final float confidence;
    public final Rectangle box;

    public Detection(String label, float confidence, Rectangle box) {
        this.label = label;
        this.confidence = confidence;
        this.box = box;
    }
}