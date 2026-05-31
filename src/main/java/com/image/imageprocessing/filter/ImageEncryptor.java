package com.image.imageprocessing.filter;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.security.*;
import java.security.spec.*;

public class ImageEncryptor {

    // AES-256 configuration
    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final String KEY_DERIVATION = "PBKDF2WithHmacSHA256";

    // Salt for key derivation — makes brute force attacks harder
    private static final byte[] SALT = {
            (byte)0x89, (byte)0x4a, (byte)0x3f, (byte)0xc2,
            (byte)0x1d, (byte)0x76, (byte)0xb5, (byte)0x3e,
            (byte)0x92, (byte)0x0f, (byte)0xa8, (byte)0x54,
            (byte)0x6c, (byte)0xd1, (byte)0xe7, (byte)0x2b
    };

    private static final int ITERATIONS = 65536;
    private static final int KEY_SIZE = 256;

    // ============ ENCRYPT ============
    public static void encrypt(File inputFile, File outputFile,
                               String password) throws Exception {

        // Step 1 — Derive AES-256 key from password
        SecretKey key = deriveKey(password);

        // Step 2 — Generate random IV (Initialization Vector)
        // IV ensures same image + same password = different encrypted output each time
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        // Step 3 — Initialize cipher in encrypt mode
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);

        // Step 4 — Read image bytes
        byte[] imageBytes = readFile(inputFile);

        // Step 5 — Encrypt image bytes
        byte[] encryptedBytes = cipher.doFinal(imageBytes);

        // Step 6 — Write IV + encrypted data to output file
        // IV is stored at beginning so we can decrypt later
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            fos.write(iv);              // First 16 bytes = IV
            fos.write(encryptedBytes);  // Rest = encrypted image
        }
    }

    // ============ DECRYPT ============
    public static byte[] decrypt(File encryptedFile,
                                 String password) throws Exception {

        // Step 1 — Read encrypted file
        byte[] fileBytes = readFile(encryptedFile);

        // Step 2 — Extract IV from first 16 bytes
        byte[] iv = new byte[16];
        System.arraycopy(fileBytes, 0, iv, 0, 16);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        // Step 3 — Extract encrypted data (everything after IV)
        byte[] encryptedBytes = new byte[fileBytes.length - 16];
        System.arraycopy(fileBytes, 16, encryptedBytes, 0, encryptedBytes.length);

        // Step 4 — Derive same key from password
        SecretKey key = deriveKey(password);

        // Step 5 — Initialize cipher in decrypt mode
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);

        // Step 6 — Decrypt and return image bytes
        // If wrong password — throws BadPaddingException automatically
        return cipher.doFinal(encryptedBytes);
    }

    // ============ KEY DERIVATION ============
    // Converts password string into AES-256 key
    // PBKDF2 makes brute force attacks computationally expensive
    private static SecretKey deriveKey(String password) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance(KEY_DERIVATION);

        KeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                SALT,
                ITERATIONS,
                KEY_SIZE
        );

        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }

    // ============ FILE HELPERS ============
    private static byte[] readFile(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) file.length()];
            fis.read(bytes);
            return bytes;
        }
    }
}