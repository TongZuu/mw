package com.example.mdb.domain;

import com.example.base.domain.AbstractBO;
import com.example.mdb.repositories.models.PartnerClientDO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Input and output of the partner client API, and the partner mclaim receives.
 * On update, a field left null keeps its current value.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PartnerClientBO extends AbstractBO<PartnerClientDO> {

    private String clientId;
    private String partnerCode;

    /** Plain api_key, input only: encrypted before it is saved and never returned. */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String apiKey;

    /** Encrypted api_key, output only: mclaim decrypts it when it sends a callback. Ignored on input. */
    private String apiKeyEnc;

    /** Boolean, not boolean, so that update can tell "not sent" (null) from false. Create treats null as true. */
    private Boolean active;

    private Set<String> permissions;

    /** business_type → callback_url */
    private Map<String, String> callbackUrls;

    /** api → flow name, e.g. {"CLAIM": "WITH_DOCUMENT"}. An API that is not here uses the STANDARD flow. */
    private Map<String, String> flows;

    @Override
    public void populateFromDO(PartnerClientDO baseDO) {
        super.populateFromDO(baseDO);
        this.setClientId(baseDO.getClientId());
        this.setPartnerCode(baseDO.getPartnerCode());
        this.setApiKeyEnc(baseDO.getApiKeyEnc());
        this.setActive(baseDO.isActive());
        // Copy into plain collections: the DO holds Hibernate collections that only work inside the transaction.
        this.setPermissions(new HashSet<>(baseDO.getPermissions()));
        this.setCallbackUrls(new HashMap<>(baseDO.getCallbackUrls()));
        this.setFlows(new HashMap<>(baseDO.getFlows()));
    }
}
