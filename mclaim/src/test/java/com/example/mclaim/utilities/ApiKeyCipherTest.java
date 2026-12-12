package com.example.mclaim.utilities;

import com.example.mclaim.properties.PartnerProperties;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiKeyCipherTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void decryptsWhatItEncrypts() {
        ApiKeyCipher cipher = cipherWithSecret(SECRET);

        String encrypted = cipher.encrypt("partner-api-key");

        assertThat(encrypted).isNotEqualTo("partner-api-key");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("partner-api-key");
    }

    @Test
    void refusesChangedValue() {
        ApiKeyCipher cipher = cipherWithSecret(SECRET);
        byte[] data = Base64.getDecoder().decode(cipher.encrypt("partner-api-key"));
        data[data.length - 1] ^= 1;

        assertThatThrownBy(() -> cipher.decrypt(Base64.getEncoder().encodeToString(data)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refusesMissingOrShortKey() {
        assertThatThrownBy(() -> cipherWithSecret(null)).hasMessageContaining("partner.api-key-secret");
        assertThatThrownBy(() -> cipherWithSecret(Base64.getEncoder().encodeToString(new byte[16])))
                .hasMessageContaining("32-byte");
    }

    private static ApiKeyCipher cipherWithSecret(String secret) {
        PartnerProperties properties = new PartnerProperties();
        properties.setApiKeySecret(secret);
        return new ApiKeyCipher(properties);
    }
}
