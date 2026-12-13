package com.example.mclaim.constant;

/**
 * Permission codes, stored in partner_permission.permission in mdb.
 * Use them in @PreAuthorize as: "@partnerPermission.has('" + Permission.CLAIM_CREATE + "')".
 */
public final class Permission {

    public static final String CLAIM_CREATE = "claim:create";
    public static final String POLICY_READ = "policy:read";

    private Permission() {
    }
}
