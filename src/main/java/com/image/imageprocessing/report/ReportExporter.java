package com.image.imageprocessing.report;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.time.LocalDateTime;

public class ReportExporter {

    public static void exportReport(
            File file,
            BufferedImage currentImage,
            boolean isBatchMode,
            String currentFileName,
            String currentImageType,
            String status,
            int queueSize
    ) throws Exception {

        long sizeBytes = currentImage.getWidth() * currentImage.getHeight() * 3L;
        double sizeKB = sizeBytes / 1024.0;

        try (PrintWriter writer = new PrintWriter(file)) {

            writer.println("=== Image Processing Report ===");
            writer.println();

            writer.println("Mode: " + (isBatchMode ? "Batch Processing" : "Single Image"));
            writer.println("File Name: " + currentFileName);
            writer.println("Type: " + currentImageType);
            writer.println("Resolution: " + currentImage.getWidth() + " x " + currentImage.getHeight());
            writer.println("Estimated Size: " + String.format("%.2f KB", sizeKB));
            writer.println();

            writer.println("Processing Summary:");
            writer.println("Status: " + status);
            writer.println("Queue Size: " + queueSize);
            writer.println();

            //writer.println("Generated At: " + LocalDateTime.now());
            java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a");

            writer.println("Generated At: " + LocalDateTime.now().format(formatter));
        }
    }
}