package com.example.mclaim.properties;

import com.example.mclaim.constant.ClientIdSource;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/** Settings under "partner" in application.yml. */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "partner")
public class PartnerProperties {

    private ClientIdSource clientIdSource = ClientIdSource.HEADER;

    /**
     * When false, every @PreAuthorize("@partnerPermission.has(...)") passes, so any known, active partner
     * can call every API. The partner must still exist in mdb and be active (401 otherwise).
     * True by default, so a missing setting never opens the APIs by accident.
     */
    private boolean permissionCheckEnabled = true;

    /** Base64 of a 256-bit AES key that decrypts partner_client.api_key_enc. Comes from a K8s secret or Vault. */
    private String apiKeySecret;

    /**
     * client_id → (api → flow name). Only partners that do not use STANDARD for some API are listed.
     * Comes from application.yml (a K8s ConfigMap), so a change goes through review and a restart, and
     * FlowConfigValidator stops startup when a name has no flow class.
     */
    private Map<String, Map<String, String>> flows = new HashMap<>();

    private final Cache cache = new Cache();

    @Getter
    @Setter
    public static class Cache {
        private Duration ttl = Duration.ofMinutes(5);
        private long maximumSize = 1000;
    }
}
