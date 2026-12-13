package com.example.mclaim.flow;

/**
 * One way of doing an API's business logic. Named after what it does (STANDARD, WITH_DOCUMENT),
 * never after a partner: partner.flows in application.yml says which partner uses which flow.
 */
public interface Flow {

    /** The flow every partner uses for an API unless partner.flows says otherwise. */
    String STANDARD = "STANDARD";

    /** The name used in partner.flows. */
    String flowName();
}
