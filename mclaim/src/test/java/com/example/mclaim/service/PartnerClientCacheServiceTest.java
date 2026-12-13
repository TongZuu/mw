package com.example.mclaim.service;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mclaim.intf.MdbPartnerClient;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class PartnerClientCacheServiceTest {

    private final MdbPartnerClient mdbPartnerClient = mock(MdbPartnerClient.class);
    private final PartnerClientCacheService cacheService =
            new PartnerClientCacheService(mdbPartnerClient, new PartnerProperties());

    @Test
    void callsMdbOnceThenUsesCache() {
        given(mdbPartnerClient.getPartnerClient("client-pa")).willReturn(ResponseSuccessBO.success(partner("client-pa")));

        assertThat(cacheService.find("client-pa")).isPresent();
        assertThat(cacheService.find("client-pa")).isPresent();

        verify(mdbPartnerClient, times(1)).getPartnerClient("client-pa");
    }

    @Test
    void evictMakesNextFindCallMdbAgain() {
        given(mdbPartnerClient.getPartnerClient("client-pa")).willReturn(ResponseSuccessBO.success(partner("client-pa")));

        cacheService.find("client-pa");
        cacheService.evict("client-pa");
        cacheService.find("client-pa");

        verify(mdbPartnerClient, times(2)).getPartnerClient("client-pa");
    }

    @Test
    void returnsEmptyFor404AndDoesNotCacheIt() {
        given(mdbPartnerClient.getPartnerClient("unknown")).willThrow(notFound());

        assertThat(cacheService.find("unknown")).isEmpty();
        assertThat(cacheService.find("unknown")).isEmpty();

        verify(mdbPartnerClient, times(2)).getPartnerClient("unknown");
    }

    private static PartnerClientResBO partner(String clientId) {
        return PartnerClientResBO.builder().clientId(clientId).partnerCode("PA").active(true).build();
    }

    private static FeignException.NotFound notFound() {
        Request request = Request.create(Request.HttpMethod.GET, "http://mdb/api/v1/partner-clients/unknown",
                Map.of(), null, StandardCharsets.UTF_8, null);
        return new FeignException.NotFound("Not Found", request, null, Map.of());
    }
}
