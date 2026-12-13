package com.example.mclaim.constant;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Permission codes: one per API, named after what it lets a partner do. Partners get them in
 * partner.clients[client_id].permissions; a code that is not here stops startup.
 * Use them in @PreAuthorize as: "@partnerPermission.has('" + Permission.CLAIM_CREATE + "')".
 */
public final class Permission {

    public static final String CLAIM_CREATE = "claim:create";
    public static final String POLICY_READ = "policy:read";

    private Permission() {
    }

    /** Every code above, read from the constants so a new one is never forgotten here. */
    public static Set<String> all() {
        return Arrays.stream(Permission.class.getFields())
                .filter(field -> Modifier.isStatic(field.getModifiers()) && field.getType() == String.class)
                .map(field -> {
                    try {
                        return (String) field.get(null);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                })
                .collect(Collectors.toUnmodifiableSet());
    }
}
