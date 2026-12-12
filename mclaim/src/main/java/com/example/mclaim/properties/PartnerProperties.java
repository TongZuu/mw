package com.example.mclaim.properties;

import com.example.mclaim.constant.ClientIdSource;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Settings under "partner" in application.yml. */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "partner")
public class PartnerProperties {

    private ClientIdSource clientIdSource = ClientIdSource.HEADER;

    /** Base64 of a 256-bit AES key that decrypts partner_client.api_key_enc. Comes from a K8s secret or Vault. */
    private String apiKeySecret;

    private final Cache cache = new Cache();

    @Getter
    @Setter
    public static class Cache {
        private Duration ttl = Duration.ofMinutes(5);
        private long maximumSize = 1000;
    }
}
