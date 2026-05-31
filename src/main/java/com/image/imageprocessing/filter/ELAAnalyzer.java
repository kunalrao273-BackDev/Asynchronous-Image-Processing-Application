package com.image.imageprocessing.filter;

import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

public class ELAAnalyzer {

    // Main method — call this with your image
    // Returns ELA result image showing tampered regions
    public static BufferedImage analyze(BufferedImage original) throws IOException {

        // Step 1 — Resave original at 90% JPEG quality
        BufferedImage resaved = resaveAsJpeg(original, 0.90f);

        // Step 2 — Compare pixel differences
        // Step 3 — Amplify differences so tampered regions are visible
        return computeELA(original, resaved, 15);
    }

    private static BufferedImage resaveAsJpeg(BufferedImage image, float quality)
            throws IOException {

        // Convert to RGB first — JPEG doesn't support transparency
        BufferedImage rgb = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );
        Graphics2D g = rgb.createGraphics();
        g.drawImage(image, 0, 0, Color.WHITE, null);
        g.dispose();

        // Write to memory at specified quality
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        ImageWriter writer = writers.next();

        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);

        writer.setOutput(new MemoryCacheImageOutputStream(baos));
        writer.write(null,
                new javax.imageio.IIOImage(rgb, null, null),
                param
        );
        writer.dispose();

        // Read back from memory
        byte[] jpegBytes = baos.toByteArray();
        return ImageIO.read(new ByteArrayInputStream(jpegBytes));
    }

    private static BufferedImage computeELA(
            BufferedImage original,
            BufferedImage resaved,
            int amplification) {

        int width = original.getWidth();
        int height = original.getHeight();

        BufferedImage ela = new BufferedImage(
                width, height,
                BufferedImage.TYPE_INT_RGB
        );

        int maxDiff = 0;

        // First pass — find maximum difference for normalization
        int[][] diffR = new int[width][height];
        int[][] diffG = new int[width][height];
        int[][] diffB = new int[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {

                // Handle size mismatch edge case
                if (x >= resaved.getWidth() || y >= resaved.getHeight()) {
                    continue;
                }

                int origRGB = original.getRGB(x, y);
                int resavedRGB = resaved.getRGB(x, y);

                int or = (origRGB >> 16) & 0xFF;
                int og = (origRGB >> 8) & 0xFF;
                int ob = origRGB & 0xFF;

                int rr = (resavedRGB >> 16) & 0xFF;
                int rg = (resavedRGB >> 8) & 0xFF;
                int rb = resavedRGB & 0xFF;

                diffR[x][y] = Math.abs(or - rr);
                diffG[x][y] = Math.abs(og - rg);
                diffB[x][y] = Math.abs(ob - rb);

                int localMax = Math.max(diffR[x][y],
                        Math.max(diffG[x][y], diffB[x][y]));
                if (localMax > maxDiff) maxDiff = localMax;
            }
        }

        // Avoid division by zero
        if (maxDiff == 0) maxDiff = 1;

        // Second pass — amplify and write to ELA image
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {

                // Amplify difference — tampered = bright, authentic = dark
                int r = clamp(diffR[x][y] * amplification * 255 / maxDiff);
                int g = clamp(diffG[x][y] * amplification * 255 / maxDiff);
                int b = clamp(diffB[x][y] * amplification * 255 / maxDiff);

                ela.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }

        return ela;
    }

    // Calculate tamper score — 0 to 100
    // Higher score = more likely tampered
    public static int getTamperScore(BufferedImage elaImage) {
        int width = elaImage.getWidth();
        int height = elaImage.getHeight();
        long totalBrightness = 0;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int rgb = elaImage.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                totalBrightness += (r + g + b);
            }
        }

        long avgBrightness = totalBrightness / (width * height * 3);

        // Map average brightness to 0-100 tamper score
        return (int) Math.min(100, avgBrightness * 100 / 128);
    }

    public static String getVerdict(int score) {
        if (score < 15) return "✅ AUTHENTIC — No signs of tampering detected";
        if (score < 35) return "⚠️ SUSPICIOUS — Possible minor edits detected";
        return "🚨 LIKELY TAMPERED — Strong signs of manipulation detected";
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}