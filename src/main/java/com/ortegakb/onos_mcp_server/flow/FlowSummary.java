package com.ortegakb.onos_mcp_server.flow;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlowSummary(
        String id,
        String deviceId,
        String appId,
        String state,
        int priority,
        String tableId,
        boolean permanent,
        Integer timeoutSec,
        String selector,
        String treatment,
        long packets,
        long bytes,
        long lifeSec) {

    public static FlowSummary from(OnosFlow flow) {
        return new FlowSummary(flow.id(), flow.deviceId(), flow.appId(), flow.state(), flow.priority(),
                flow.tableId(), flow.permanent(), flow.permanent() ? null : flow.timeout(),
                FlowFormatter.selector(flow.selector()), FlowFormatter.treatment(flow.treatment()),
                flow.packets(), flow.bytes(), flow.life());
    }
}
