package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.security.PartnerContext;
import org.springframework.stereotype.Service;

@Service
public class PaClaimService implements PartnerClaimService {

    @Override
    public PartnerCode code() {
        return PartnerCode.PA;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request, PartnerContext partner) {
        // PA's claim logic goes here (existing business logic, plus what differs for PA).
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
