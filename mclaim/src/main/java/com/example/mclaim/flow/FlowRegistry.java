package com.example.mclaim.flow;

import com.example.mclaim.error.FlowNotFoundException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the flow of one API by name. Extend it once per API and let Spring pass in that API's flows:
 * see ClaimFlowRegistry.
 *
 * <p>Fails at startup when two flows share a name or there is no STANDARD flow, so these mistakes
 * never reach a request.
 */
public abstract class FlowRegistry<T extends Flow> {

    private final String api;
    private final Map<String, T> flows = new HashMap<>();

    protected FlowRegistry(String api, List<T> flowBeans) {
        this.api = api;
        for (T flow : flowBeans) {
            T previous = flows.put(flow.flowName(), flow);
            if (previous != null) {
                throw new IllegalStateException("Two " + api + " flows named " + flow.flowName() + ": "
                        + previous.getClass().getSimpleName() + " and " + flow.getClass().getSimpleName());
            }
        }
        if (!flows.containsKey(Flow.STANDARD)) {
            throw new IllegalStateException("No " + Flow.STANDARD + " flow for " + api);
        }
    }

    /** The API these flows belong to, as used in partner.flows, e.g. CLAIM. */
    public String api() {
        return api;
    }

    public boolean has(String flowName) {
        return flows.containsKey(flowName);
    }

    /**
     * Throws FlowNotFoundException when no flow has this name. FlowConfigValidator checks partner.flows
     * at startup, so this happens only if that check is bypassed.
     * It never falls back to STANDARD: running the wrong logic for a partner is worse than failing.
     */
    public T get(String flowName) {
        T flow = flows.get(flowName);
        if (flow == null) {
            throw new FlowNotFoundException(api, flowName);
        }
        return flow;
    }
}
