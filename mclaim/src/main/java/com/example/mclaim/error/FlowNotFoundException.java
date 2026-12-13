package com.example.mclaim.error;

/** partner_flow names a flow that mclaim has no class for: fix the data in mdb, or deploy the flow first. */
public class FlowNotFoundException extends RuntimeException {

    public FlowNotFoundException(String api, String flowName) {
        super("No " + api + " flow named " + flowName + ": check partner_flow in mdb");
    }
}
