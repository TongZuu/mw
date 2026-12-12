package com.example.mclaim.utilities;

import com.example.mclaim.properties.PartnerProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM for partner_client.api_key_enc. Stored format: base64(12-byte IV || ciphertext with tag).
 * The key comes from partner.api-key-secret. Use encrypt() to prepare the value to put in mdb.
 */
@Component
public class ApiKeyCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_LENGTH = 32;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public ApiKeyCipher(PartnerProperties partnerProperties) {
        String secret = partnerProperties.getApiKeySecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Set partner.api-key-secret");
        }
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        if (keyBytes.length != KEY_LENGTH) {
            throw new IllegalStateException("partner.api-key-secret must be the base64 of a 32-byte key");
        }
        this.key = new SecretKeySpec(keyBytes, "AES");
    }

    public String encrypt(String plainText) {
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(IV_LENGTH + encrypted.length).put(iv).put(encrypted).array();
            return Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot encrypt api_key", e);
        }
    }

    public String decrypt(String encryptedText) {
        byte[] data = Base64.getDecoder().decode(encryptedText);
        if (data.length <= IV_LENGTH) {
            throw new IllegalArgumentException("Encrypted api_key is too short");
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, data, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(data, IV_LENGTH, data.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot decrypt api_key: wrong key or the value was changed", e);
        }
    }
}
