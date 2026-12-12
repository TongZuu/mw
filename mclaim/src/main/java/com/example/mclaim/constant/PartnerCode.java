package com.example.mclaim.constant;

import java.util.Arrays;
import java.util.Optional;

/** Values must match partner_client.partner_code in mdb. Add a value here for each new partner. */
public enum PartnerCode {
    PA,
    PB;

    public static Optional<PartnerCode> from(String code) {
        return Arrays.stream(values())
                .filter(value -> value.name().equalsIgnoreCase(code))
                .findFirst();
    }
}
