package com.example.mclaim.security;

import com.example.mclaim.properties.PartnerProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Permission check used in @PreAuthorize, so it can be switched off with partner.permission-check-enabled:
 * {@code @PreAuthorize("@partnerPermission.has('" + Permission.CLAIM_CREATE + "')")}.
 */
@Slf4j
@Component("partnerPermission")
@RequiredArgsConstructor
public class PartnerPermissionChecker {

    private final PartnerProperties partnerProperties;

    @PostConstruct
    void warnWhenOff() {
        if (!partnerProperties.isPermissionCheckEnabled()) {
            log.warn("partner.permission-check-enabled is false: every known, active partner can call every API");
        }
    }

    public boolean has(String permission) {
        if (!partnerProperties.isPermissionCheckEnabled()) {
            return true;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(permission::equals);
    }
}
