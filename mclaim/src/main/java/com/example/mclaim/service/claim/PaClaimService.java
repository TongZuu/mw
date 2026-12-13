package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import org.springframework.stereotype.Service;

@Service
public class PaClaimService implements PartnerClaimService {

    @Override
    public PartnerCode code() {
        return PartnerCode.PA;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request) {
        // PA's claim logic goes here (existing business logic, plus what differs for PA).
        // Need the clientId, e.g. to store it with the claim for later callbacks?
        // String clientId = PartnerContextHolder.currentClientId();
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
