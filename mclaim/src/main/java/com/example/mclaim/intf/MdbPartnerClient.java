package com.example.mclaim.intf;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Calls mdb's GET /api/v1/partner-clients/{clientId}. Reuse the existing mdb URL property if there is one.
 * Still Spring Cloud style; it changes to the project's Feign style (@RequestLine) once that setup is known.
 */
@FeignClient(name = "mdbPartnerClient", url = "${mdb.url}")
public interface MdbPartnerClient {

    /** Throws FeignException.NotFound when mdb answers 404 (ErrorNotFoundException: no partner with this client_id). */
    @GetMapping("/api/v1/partner-clients/{clientId}")
    ResponseSuccessBO<PartnerClientResBO> getPartnerClient(@PathVariable("clientId") String clientId);
}
