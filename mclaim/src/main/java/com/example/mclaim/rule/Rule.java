package com.example.mclaim.rule;

/**
 * One way of doing an API's business logic. Named after what it does (STANDARD, WITH_DOCUMENT),
 * never after a partner: partner.clients[client_id].rules in application.yml says which partner uses which rule.
 */
public interface Rule {

    /** The rule every partner uses for an API unless partner.clients[client_id].rules says otherwise. */
    String STANDARD = "STANDARD";

    /** The name used in partner.clients[client_id].rules. */
    String ruleName();
}
