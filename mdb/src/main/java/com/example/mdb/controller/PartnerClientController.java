package com.example.mdb.controller;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.facade.PartnerClientFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Internal API: the lookup mclaim uses, and CRUD for admins. Not for partners.
 * Responses carry the encrypted api_key, so keep these endpoints reachable inside the cluster only.
 */
@RestController
@RequestMapping("/api/v1/partner-clients")
@RequiredArgsConstructor
public class PartnerClientController {

    private final PartnerClientFacade partnerClientFacade;

    /**
     * Lookup for mclaim: 200 with the partner, or 404 when the client_id is unknown. Inactive partners are
     * returned too. This one moves to the POST + ResponseSuccessBO style when mclaim's Feign client is rewritten.
     */
    @GetMapping("/{clientId}")
    public ResponseEntity<PartnerClientBO> getPartnerClient(@PathVariable("clientId") String clientId) {
        return ResponseEntity.of(partnerClientFacade.getPartnerClient(clientId));
    }

    @PostMapping("/list")
    public ResponseSuccessBO<List<PartnerClientBO>> listPartnerClients() {
        return ResponseSuccessBO.success(partnerClientFacade.listPartnerClients());
    }

    @PostMapping("/get")
    public ResponseSuccessBO<PartnerClientBO> getPartnerClient(@RequestBody PartnerClientBO input)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(partnerClientFacade.getPartnerClient(input));
    }

    @PostMapping("/create")
    public ResponseSuccessBO<PartnerClientBO> createPartnerClient(@RequestBody PartnerClientBO input)
            throws ResultException {
        return ResponseSuccessBO.success(partnerClientFacade.createPartnerClient(input));
    }

    @PostMapping("/update")
    public ResponseSuccessBO<PartnerClientBO> updatePartnerClient(@RequestBody PartnerClientBO input)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(partnerClientFacade.updatePartnerClient(input));
    }

    @PostMapping("/delete")
    public ResponseSuccessBO<Void> deletePartnerClient(@RequestBody PartnerClientBO input)
            throws ResultException, ErrorNotFoundException {
        partnerClientFacade.deletePartnerClient(input);
        return ResponseSuccessBO.success(null);
    }
}
