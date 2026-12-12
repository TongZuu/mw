package com.example.mdb.controller;

import com.example.mdb.domain.PartnerClientResBO;
import com.example.mdb.facade.PartnerClientFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Internal API for mclaim. It returns the encrypted api_key, so keep it reachable inside the cluster only. */
@RestController
@RequestMapping("/api/v1/partner-clients")
@RequiredArgsConstructor
public class PartnerClientController {

    private final PartnerClientFacade partnerClientFacade;

    /** 200 with the partner, or 404 when the client_id is unknown. Inactive partners are returned too. */
    @GetMapping("/{clientId}")
    public ResponseEntity<PartnerClientResBO> getPartnerClient(@PathVariable("clientId") String clientId) {
        return ResponseEntity.of(partnerClientFacade.getPartnerClient(clientId));
    }
}
