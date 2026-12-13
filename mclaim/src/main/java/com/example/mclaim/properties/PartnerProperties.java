package com.example.mclaim.properties;

import com.example.mclaim.constant.ClientIdSource;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Settings under "partner" in application.yml. */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "partner")
public class PartnerProperties {

    private ClientIdSource clientIdSource = ClientIdSource.HEADER;

    /**
     * The partner of requests that carry no client_id, for a partner that called mclaim before client_ids
     * existed. Must be a client_id in mdb (a placeholder until the partner sends its real one) and in
     * partner.clients. Empty: a request with no client_id gets 401. Remove it once that partner sends its own.
     */
    private String defaultClientId;

    /**
     * When false, every @PreAuthorize("@partnerPermission.has(...)") passes, so any known, active partner
     * can call every API. The partner must still exist in mdb and be active (401 otherwise).
     * True by default, so a missing setting never opens the APIs by accident.
     */
    private boolean permissionCheckEnabled = true;

    /** Base64 of a 256-bit AES key that decrypts partner_client.api_key_enc. Comes from a K8s secret or Vault. */
    private String apiKeySecret;

    /**
     * client_id → what that partner may call and which rules it uses. Comes from application.yml (a K8s
     * ConfigMap), so a change goes through review and a rollout, and PartnerConfigValidator stops startup on
     * an unknown permission, API or rule name. A partner must also exist and be active in mdb (401 otherwise).
     */
    private Map<String, Client> clients = new HashMap<>();

    private final Cache cache = new Cache();

    /** One partner in partner.clients. */
    @Getter
    @Setter
    public static class Client {

        /** Permission codes from the Permission class, e.g. claim:create. */
        private Set<String> permissions = new HashSet<>();

        /** api → rule name. An API not listed uses STANDARD, so list only the exceptions. */
        private Map<String, String> rules = new HashMap<>();
    }

    @Getter
    @Setter
    public static class Cache {
        private Duration ttl = Duration.ofMinutes(5);
        private long maximumSize = 1000;
    }
}
