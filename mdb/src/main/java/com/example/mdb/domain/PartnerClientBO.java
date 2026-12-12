package com.example.mdb.domain;

import com.example.base.domain.AbstractBO;
import com.example.mdb.repositories.models.PartnerClientDO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A partner client as mdb returns it to mclaim. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PartnerClientBO extends AbstractBO<PartnerClientDO> {

    private String clientId;
    private String partnerCode;
    /** Still encrypted: mclaim decrypts it only when it sends a callback. */
    private String apiKeyEnc;
    private boolean active;
    private Set<String> permissions;
    /** business_type → callback_url */
    private Map<String, String> callbackUrls;

    @Override
    public void populateFromDO(PartnerClientDO baseDO) {
        super.populateFromDO(baseDO);
        // Copy into plain collections: the DO holds Hibernate collections that only work inside the transaction.
        this.setPermissions(new HashSet<>(baseDO.getPermissions()));
        this.setCallbackUrls(new HashMap<>(baseDO.getCallbackUrls()));
    }
}
