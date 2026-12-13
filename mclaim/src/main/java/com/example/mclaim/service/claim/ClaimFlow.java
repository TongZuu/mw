package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.flow.Flow;

/**
 * One way of creating a claim. Add an implementation when a partner needs behaviour no flow has yet;
 * ClaimFlowRegistry finds it by flowName(). Use PartnerContextHolder when the clientId is needed.
 */
public interface ClaimFlow extends Flow {

    ClaimResBO createClaim(ClaimReqBO request);
}
