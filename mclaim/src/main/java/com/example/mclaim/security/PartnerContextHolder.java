package com.example.mclaim.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * The partner of the current request, as PartnerAuthFilter identified it. Use it instead of passing
 * clientId or PartnerContext through every method.
 *
 * <p>Works only on the request's thread. Code that runs elsewhere (a scheduler, a batch, an event listener,
 * {@code @Async}, {@code CompletableFuture}) has no partner here: pass the clientId to that code explicitly.
 */
public final class PartnerContextHolder {

    private PartnerContextHolder() {
    }

    /** Throws IllegalStateException outside a partner request, so a missing partner is never silently null. */
    public static PartnerContext current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof PartnerAuthenticationToken token) {
            return token.getPartner();
        }
        throw new IllegalStateException("No partner on this thread: not inside a partner request");
    }

    public static String currentClientId() {
        return current().clientId();
    }
}
