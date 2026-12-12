package com.example.mdb.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;
import java.util.Set;

/** A partner client as mdb returns it to mclaim. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartnerClientResBO {

    private String clientId;
    private String partnerCode;
    /** Still encrypted: mclaim decrypts it only when it sends a callback. */
    private String apiKeyEnc;
    private boolean active;
    private Set<String> permissions;
    /** business_type → callback_url */
    private Map<String, String> callbackUrls;
}
