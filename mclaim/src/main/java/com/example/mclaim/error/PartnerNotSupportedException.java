package com.example.mclaim.error;

import com.example.mclaim.constant.PartnerCode;

/** A partner has the permission for an API, but no service class handles that API for its partner code. */
public class PartnerNotSupportedException extends RuntimeException {

    public PartnerNotSupportedException(PartnerCode partnerCode, String api) {
        super("No " + api + " service for partner " + partnerCode);
    }
}
