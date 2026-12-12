package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.security.PartnerContext;
import org.springframework.stereotype.Service;

@Service
public class PbClaimService implements PartnerClaimService {

    @Override
    public PartnerCode code() {
        return PartnerCode.PB;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request, PartnerContext partner) {
        // PB's claim logic goes here (existing business logic, plus what differs for PB).
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
