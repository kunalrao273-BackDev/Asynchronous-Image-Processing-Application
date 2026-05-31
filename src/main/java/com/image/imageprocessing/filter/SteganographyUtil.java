package com.image.imageprocessing.filter;

import java.awt.image.BufferedImage;

public class SteganographyUtil {

    // Delimiter — marks end of hidden message
    private static final String DELIMITER = "<<<END>>>";

    // ============ HIDE MESSAGE ============
    public static BufferedImage hideMessage(
            BufferedImage original, String message) throws Exception {

        String fullMessage = message + DELIMITER;
        int[] bits = textToBits(fullMessage);

        // Check if image is large enough to hold message
        int maxBits = original.getWidth() * original.getHeight() * 3;
        if (bits.length > maxBits) {
            throw new Exception(
                    "Message too long for this image.\n" +
                            "Max characters: " + (maxBits / 8) + "\n" +
                            "Your message: " + fullMessage.length() + " characters"
            );
        }

        // Deep copy — don't modify original
        BufferedImage result = deepCopy(original);

        int bitIndex = 0;

        outer:
        for (int y = 0; y < result.getHeight(); y++) {
            for (int x = 0; x < result.getWidth(); x++) {
                if (bitIndex >= bits.length) break outer;

                int rgb = result.getRGB(x, y);

                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Hide one bit in each channel per pixel
                if (bitIndex < bits.length)
                    r = (r & 0xFE) | bits[bitIndex++];

                if (bitIndex < bits.length)
                    g = (g & 0xFE) | bits[bitIndex++];

                if (bitIndex < bits.length)
                    b = (b & 0xFE) | bits[bitIndex++];

                result.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }

        return result;
    }

    // ============ EXTRACT MESSAGE ============
    public static String extractMessage(BufferedImage image) throws Exception {

        StringBuilder bits = new StringBuilder();

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);

                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Extract LSB from each channel
                bits.append(r & 1);
                bits.append(g & 1);
                bits.append(b & 1);
            }
        }

        // Convert bits back to text
        String fullText = bitsToText(bits.toString());

        // Find and remove delimiter
        int delimiterIndex = fullText.indexOf(DELIMITER);
        if (delimiterIndex == -1) {
            throw new Exception(
                    "No hidden message found in this image.\n" +
                            "Make sure this image was encoded using this app."
            );
        }

        return fullText.substring(0, delimiterIndex);
    }

    // ============ HELPER METHODS ============

    private static int[] textToBits(String text) {
        byte[] bytes = text.getBytes();
        int[] bits = new int[bytes.length * 8];
        int index = 0;

        for (byte b : bytes) {
            for (int i = 7; i >= 0; i--) {
                bits[index++] = (b >> i) & 1;
            }
        }
        return bits;
    }

    private static String bitsToText(String bits) {
        StringBuilder text = new StringBuilder();
        int len = (bits.length() / 8) * 8;

        for (int i = 0; i + 7 < len; i += 8) {
            String byteStr = bits.substring(i, i + 8);
            int charCode = Integer.parseInt(byteStr, 2);

            // Stop at null character
            if (charCode == 0) break;
            text.append((char) charCode);

            // Early exit if delimiter found — saves time
            if (text.toString().contains("<<<END>>>")) break;
        }

        return text.toString();
    }

    private static BufferedImage deepCopy(BufferedImage source) {
        BufferedImage copy = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );
        copy.getGraphics().drawImage(source, 0, 0, null);
        return copy;
    }
}