package com.example.mclaim.service;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mclaim.intf.MdbPartnerClient;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Partner lookups from mdb, cached in memory. */
@Slf4j
@Service
public class PartnerClientCacheService {

    private final MdbPartnerClient mdbPartnerClient;
    private final Cache<String, PartnerClientResBO> cache;

    public PartnerClientCacheService(MdbPartnerClient mdbPartnerClient, PartnerProperties partnerProperties) {
        this.mdbPartnerClient = mdbPartnerClient;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(partnerProperties.getCache().getTtl())
                .maximumSize(partnerProperties.getCache().getMaximumSize())
                .build();
    }

    /**
     * The partner for this client_id, or empty if mdb has none. Unknown client_ids are not cached,
     * so a partner added in mdb works on the next request. Other mdb errors are thrown as they are.
     */
    public Optional<PartnerClientResBO> find(String clientId) {
        return Optional.ofNullable(cache.get(clientId, this::loadFromMdb));
    }

    /** Call after changing a partner in mdb, so the change applies before the TTL ends. */
    public void evict(String clientId) {
        cache.invalidate(clientId);
    }

    public void evictAll() {
        cache.invalidateAll();
    }

    private PartnerClientResBO loadFromMdb(String clientId) {
        try {
            ResponseSuccessBO<PartnerClientResBO> response = mdbPartnerClient.getPartnerClient(clientId);
            return response == null ? null : response.getResult();
        } catch (FeignException.NotFound e) {
            log.warn("No partner in mdb for client_id {}", clientId);
            return null;
        }
    }
}
