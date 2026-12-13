package com.example.mclaim.flow;

/**
 * One way of doing an API's business logic. Named after what it does (STANDARD, WITH_DOCUMENT),
 * never after a partner: mdb's partner_flow says which partner uses which flow.
 */
public interface Flow {

    /** The flow every partner uses for an API unless partner_flow says otherwise. */
    String STANDARD = "STANDARD";

    /** The name stored in partner_flow.flow. */
    String flowName();
}
