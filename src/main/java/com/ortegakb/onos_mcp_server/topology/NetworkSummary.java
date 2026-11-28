package com.ortegakb.onos_mcp_server.topology;

import java.util.List;
import java.util.Map;

import com.ortegakb.onos_mcp_server.flow.FlowCounts;

public record NetworkSummary(
        Devices devices,
        int hosts,
        Links links,
        int clusters,
        FlowCounts flows,
        List<String> activeApplications) {

    public record Devices(int total, int available, List<String> unavailable) {
    }

    public record Links(int total, Map<String, Long> byState) {
    }
}
