package com.example.mclaim.service.claim;

import com.example.mclaim.flow.FlowApi;
import com.example.mclaim.flow.FlowRegistry;
import org.springframework.stereotype.Component;

import java.util.List;

/** The claim flows by name. Spring passes in every ClaimFlow bean. */
@Component
public class ClaimFlowRegistry extends FlowRegistry<ClaimFlow> {

    public ClaimFlowRegistry(List<ClaimFlow> claimFlows) {
        super(FlowApi.CLAIM, claimFlows);
    }
}
