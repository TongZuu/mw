package com.example.mclaim.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

/**
 * Authentication set by PartnerAuthFilter. A controller method can take it as a parameter
 * to get the partner: {@code create(@RequestBody ClaimReqBO req, PartnerAuthenticationToken auth)}.
 */
public class PartnerAuthenticationToken extends AbstractAuthenticationToken {

    private final PartnerContext partner;

    public PartnerAuthenticationToken(PartnerContext partner, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.partner = partner;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public Object getPrincipal() {
        return partner.clientId();
    }

    public PartnerContext getPartner() {
        return partner;
    }
}
