package com.example.mclaim.error;

/** A rule name in partner.clients has no class. PartnerConfigValidator normally stops this at startup. */
public class RuleNotFoundException extends RuntimeException {

    public RuleNotFoundException(String api, String ruleName) {
        super("No " + api + " rule named " + ruleName + ": check partner.clients[client_id].rules in application.yml");
    }
}
