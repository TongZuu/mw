package com.example.mclaim.error;

/** partner.flows names a flow that mclaim has no class for. FlowConfigValidator normally stops this at startup. */
public class FlowNotFoundException extends RuntimeException {

    public FlowNotFoundException(String api, String flowName) {
        super("No " + api + " flow named " + flowName + ": check partner.flows in application.yml");
    }
}
