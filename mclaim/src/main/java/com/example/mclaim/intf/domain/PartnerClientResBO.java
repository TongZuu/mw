package com.example.mclaim.intf.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/** A partner client as mdb returns it. Same fields as mdb's PartnerClientResBO. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartnerClientResBO {

    private String clientId;
    private String partnerCode;
    private String apiKeyEnc;
    private boolean active;
    /** business_type → callback_url */
    private Map<String, String> callbackUrls;
}
