package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.security.PartnerContext;

/** Claim logic for one partner. Add one implementation per partner; the registry finds it by code(). */
public interface PartnerClaimService {

    PartnerCode code();

    ClaimResBO createClaim(ClaimReqBO request, PartnerContext partner);
}
