package com.image.imageprocessing.job;

import java.awt.image.BufferedImage;

public class Job {
    public String jobId;
    public BufferedImage image;
    public String type;
    public String status = "PENDING";
    public int index;

    public Job(String jobId, BufferedImage image, String type, int index) {
        this.jobId = jobId;
        this.image = image;
        this.type = type;
        this.index = index;
    }
}