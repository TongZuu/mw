package com.example.mclaim.constant;

/**
 * Where PartnerAuthFilter reads the client_id. Only the configured source is read, never both:
 * if the sidecar forwards the JWT but does not strip X-Client-Id, a caller could otherwise
 * set that header to pretend to be another partner.
 */
public enum ClientIdSource {
    /** X-Client-Id header set by the sidecar. */
    HEADER,
    /** azp claim of the forwarded "Authorization: Bearer" JWT, read without checking the signature. */
    BEARER_JWT
}
