package com.example.mclaim.security;

import com.example.mclaim.constant.PartnerCode;

import java.util.Set;

/** The partner making the current request. Only active partners with a known partner code get one. */
public record PartnerContext(String clientId, PartnerCode partnerCode, Set<String> permissions) {
}
