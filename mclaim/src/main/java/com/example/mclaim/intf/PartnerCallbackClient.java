package com.example.mclaim.intf;

import com.example.mclaim.intf.domain.CallbackReqBO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.net.URI;

/**
 * Calls a partner back. The URL differs per partner, so it is passed in as a URI:
 * Feign sends the request to that URI and ignores the placeholder url below.
 */
@FeignClient(name = "partnerCallbackClient", url = "http://placeholder")
public interface PartnerCallbackClient {

    @PostMapping
    void sendCallback(URI callbackUrl,
                      @RequestHeader("x-api-key") String apiKey,
                      @RequestBody CallbackReqBO payload);
}
