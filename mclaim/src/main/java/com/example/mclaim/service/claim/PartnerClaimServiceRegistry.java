package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.error.PartnerNotSupportedException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Picks the PartnerClaimService for a partner code. Spring passes in every PartnerClaimService bean. */
@Component
public class PartnerClaimServiceRegistry {

    private final Map<PartnerCode, PartnerClaimService> services = new EnumMap<>(PartnerCode.class);

    public PartnerClaimServiceRegistry(List<PartnerClaimService> partnerClaimServices) {
        for (PartnerClaimService service : partnerClaimServices) {
            PartnerClaimService previous = services.put(service.code(), service);
            if (previous != null) {
                throw new IllegalStateException("Two claim services for partner " + service.code() + ": "
                        + previous.getClass().getSimpleName() + " and " + service.getClass().getSimpleName());
            }
        }
    }

    public PartnerClaimService get(PartnerCode partnerCode) {
        PartnerClaimService service = services.get(partnerCode);
        if (service == null) {
            throw new PartnerNotSupportedException(partnerCode, "claim");
        }
        return service;
    }
}
