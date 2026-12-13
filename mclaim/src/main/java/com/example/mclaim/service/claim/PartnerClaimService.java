package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;

/**
 * Claim logic for one partner. Add one implementation per partner; the registry finds it by code().
 * Methods take no partner parameter: use PartnerContextHolder when the clientId is needed.
 */
public interface PartnerClaimService {

    PartnerCode code();

    ClaimResBO createClaim(ClaimReqBO request);
}
