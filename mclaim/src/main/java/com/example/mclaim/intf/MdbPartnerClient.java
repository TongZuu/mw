package com.example.mclaim.intf;

import com.example.mclaim.intf.domain.PartnerClientResBO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Reuse the existing mdb URL property if the project already has one. */
@FeignClient(name = "mdbPartnerClient", url = "${mdb.url}")
public interface MdbPartnerClient {

    /** Throws FeignException.NotFound when mdb has no partner with this client_id. */
    @GetMapping("/api/v1/partner-clients/{clientId}")
    PartnerClientResBO getPartnerClient(@PathVariable("clientId") String clientId);
}
