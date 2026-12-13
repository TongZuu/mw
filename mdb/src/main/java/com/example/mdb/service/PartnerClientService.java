package com.example.mdb.service;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.repositories.PartnerClientRepository;
import com.example.mdb.repositories.PermissionRepository;
import com.example.mdb.repositories.models.PartnerClientDO;
import com.example.mdb.repositories.models.PermissionDO;
import com.example.mdb.util.ApiKeyCipher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Partner clients: the lookup mclaim uses, and CRUD for admins.
 * rollbackFor = Exception.class: the exceptions here are checked, and Spring does not roll back on those by default.
 * Changes reach mclaim when its cache entry expires (partner.cache.ttl, 5 minutes by default).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PartnerClientService {

    private final PartnerClientRepository partnerClientRepository;
    private final PermissionRepository permissionRepository;
    private final ApiKeyCipher apiKeyCipher;

    @Transactional(readOnly = true)
    public List<PartnerClientBO> listPartnerClients() {
        return partnerClientRepository.findAllWithDetails().stream().map(PartnerClientService::toBO).toList();
    }

    /** Also mclaim's lookup, on every partner request (through mclaim's cache). */
    @Transactional(readOnly = true)
    public PartnerClientBO getPartnerClient(PartnerClientBO input) throws ResultException, ErrorNotFoundException {
        requireClientId(input);
        return toBO(findPartnerClient(input.getClientId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public PartnerClientBO createPartnerClient(PartnerClientBO input) throws ResultException {
        requireClientId(input);
        if (!StringUtils.hasText(input.getPartnerCode())) {
            throw new ResultException("1", "partnerCode is required");
        }
        if (partnerClientRepository.existsById(input.getClientId())) {
            throw new ResultException("1", "Partner client already exists: " + input.getClientId());
        }
        Set<String> permissions = input.getPermissions() == null ? Set.of() : input.getPermissions();
        Map<String, String> callbackUrls = input.getCallbackUrls() == null ? Map.of() : input.getCallbackUrls();
        Map<String, String> flows = input.getFlows() == null ? Map.of() : input.getFlows();
        requireKnownPermissions(permissions);
        requireValidCallbackUrls(callbackUrls);
        requireValidFlows(flows);

        PartnerClientDO partnerClient = PartnerClientDO.builder()
                .clientId(input.getClientId())
                .partnerCode(input.getPartnerCode())
                .apiKeyEnc(StringUtils.hasText(input.getApiKey()) ? apiKeyCipher.encrypt(input.getApiKey()) : null)
                .active(input.getActive() == null || input.getActive())
                .build();
        partnerClient.getPermissions().addAll(permissions);
        partnerClient.getCallbackUrls().putAll(callbackUrls);
        partnerClient.getFlows().putAll(flows);

        PartnerClientDO saved = partnerClientRepository.save(partnerClient);
        log.info("PartnerClientService :: created partner client {} ({})", saved.getClientId(), saved.getPartnerCode());
        return toBO(saved);
    }

    /**
     * Changes only the fields that are not null. permissions, callbackUrls and flows, when sent,
     * replace the whole current set. apiKey, when sent, replaces the stored key.
     */
    @Transactional(rollbackFor = Exception.class)
    public PartnerClientBO updatePartnerClient(PartnerClientBO input) throws ResultException, ErrorNotFoundException {
        requireClientId(input);
        PartnerClientDO partnerClient = findPartnerClient(input.getClientId());

        if (StringUtils.hasText(input.getPartnerCode())) {
            partnerClient.setPartnerCode(input.getPartnerCode());
        }
        if (input.getActive() != null) {
            partnerClient.setActive(input.getActive());
        }
        if (StringUtils.hasText(input.getApiKey())) {
            partnerClient.setApiKeyEnc(apiKeyCipher.encrypt(input.getApiKey()));
        }
        if (input.getPermissions() != null) {
            requireKnownPermissions(input.getPermissions());
            partnerClient.getPermissions().clear();
            partnerClient.getPermissions().addAll(input.getPermissions());
        }
        if (input.getCallbackUrls() != null) {
            requireValidCallbackUrls(input.getCallbackUrls());
            partnerClient.getCallbackUrls().clear();
            partnerClient.getCallbackUrls().putAll(input.getCallbackUrls());
        }
        if (input.getFlows() != null) {
            requireValidFlows(input.getFlows());
            partnerClient.getFlows().clear();
            partnerClient.getFlows().putAll(input.getFlows());
        }
        log.info("PartnerClientService :: updated partner client {}", partnerClient.getClientId());
        return toBO(partnerClient);
    }

    /**
     * Deletes the partner with its permissions and callbacks. To stop a partner but keep its data,
     * update it with active = false instead.
     */
    @Transactional(rollbackFor = Exception.class)
    public void deletePartnerClient(PartnerClientBO input) throws ResultException, ErrorNotFoundException {
        requireClientId(input);
        PartnerClientDO partnerClient = findPartnerClient(input.getClientId());
        partnerClientRepository.delete(partnerClient);
        log.info("PartnerClientService :: deleted partner client {}", partnerClient.getClientId());
    }

    private PartnerClientDO findPartnerClient(String clientId) throws ErrorNotFoundException {
        return partnerClientRepository.findWithDetailsByClientId(clientId)
                .orElseThrow(() -> new ErrorNotFoundException("data not found"));
    }

    private void requireKnownPermissions(Set<String> codes) throws ResultException {
        if (codes.isEmpty()) {
            return;
        }
        Set<String> known = permissionRepository.findAllById(codes).stream()
                .map(PermissionDO::getCode)
                .collect(Collectors.toSet());
        Set<String> unknown = new HashSet<>(codes);
        unknown.removeAll(known);
        if (!unknown.isEmpty()) {
            throw new ResultException("1", "Unknown permission(s): " + unknown.stream().sorted().toList());
        }
    }

    /**
     * api and flow must not be blank. Whether the flow name exists is checked by mclaim, which holds the flow
     * classes: mdb does not know them.
     */
    private static void requireValidFlows(Map<String, String> flows) throws ResultException {
        for (Map.Entry<String, String> entry : flows.entrySet()) {
            if (!StringUtils.hasText(entry.getKey()) || !StringUtils.hasText(entry.getValue())) {
                throw new ResultException("1", "Invalid flow for api " + entry.getKey() + ": api and flow are required");
            }
        }
    }

    /** Callback URLs must be absolute http(s) URLs: mclaim sends the api_key to them. */
    private static void requireValidCallbackUrls(Map<String, String> callbackUrls) throws ResultException {
        for (Map.Entry<String, String> entry : callbackUrls.entrySet()) {
            if (!StringUtils.hasText(entry.getKey()) || !isHttpUrl(entry.getValue())) {
                throw new ResultException("1", "Invalid callback for business type " + entry.getKey()
                        + ": the URL must start with https:// or http://");
            }
        }
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && StringUtils.hasText(uri.getHost());
        } catch (IllegalArgumentException | NullPointerException e) {
            return false;
        }
    }

    private static void requireClientId(PartnerClientBO input) throws ResultException {
        if (input == null || !StringUtils.hasText(input.getClientId())) {
            throw new ResultException("1", "clientId is required");
        }
    }

    private static PartnerClientBO toBO(PartnerClientDO partnerClientDO) {
        PartnerClientBO response = new PartnerClientBO();
        response.populateFromDO(partnerClientDO);
        return response;
    }
}
