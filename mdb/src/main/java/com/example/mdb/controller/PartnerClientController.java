package com.example.mdb.controller;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.facade.PartnerClientFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Partner clients. Internal API: mclaim uses GET /{clientId}; admins use the rest. Not for partners.
 * Responses carry the encrypted api_key, so keep it reachable inside the cluster only.
 *
 * <pre>
 * GET    /api/v1/partner-clients              list
 * GET    /api/v1/partner-clients/{clientId}   get one (mclaim's lookup)
 * POST   /api/v1/partner-clients              create
 * PATCH  /api/v1/partner-clients/{clientId}   update the fields that are sent
 * DELETE /api/v1/partner-clients/{clientId}   delete
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/partner-clients")
@RequiredArgsConstructor
public class PartnerClientController {

    private final PartnerClientFacade partnerClientFacade;

    @GetMapping
    public ResponseSuccessBO<List<PartnerClientBO>> listPartnerClients() {
        return ResponseSuccessBO.success(partnerClientFacade.listPartnerClients());
    }

    @GetMapping("/{clientId}")
    public ResponseSuccessBO<PartnerClientBO> getPartnerClient(@PathVariable("clientId") String clientId)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(partnerClientFacade.getPartnerClient(withClientId(new PartnerClientBO(), clientId)));
    }

    @PostMapping
    public ResponseSuccessBO<PartnerClientBO> createPartnerClient(@RequestBody PartnerClientBO input)
            throws ResultException {
        return ResponseSuccessBO.success(partnerClientFacade.createPartnerClient(input));
    }

    /** The client_id in the URL wins over any clientId in the body. */
    @PatchMapping("/{clientId}")
    public ResponseSuccessBO<PartnerClientBO> updatePartnerClient(@PathVariable("clientId") String clientId,
                                                                  @RequestBody PartnerClientBO input)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(partnerClientFacade.updatePartnerClient(withClientId(input, clientId)));
    }

    @DeleteMapping("/{clientId}")
    public ResponseSuccessBO<Void> deletePartnerClient(@PathVariable("clientId") String clientId)
            throws ResultException, ErrorNotFoundException {
        partnerClientFacade.deletePartnerClient(withClientId(new PartnerClientBO(), clientId));
        return ResponseSuccessBO.success(null);
    }

    private static PartnerClientBO withClientId(PartnerClientBO input, String clientId) {
        input.setClientId(clientId);
        return input;
    }
}
