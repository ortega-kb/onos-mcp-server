package com.ortegakb.onos_mcp_server.flow;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;

public record FlowCounts(int total, Map<String, Long> byState) {

    public static FlowCounts of(List<OnosFlow> flows) {
        Map<String, Long> byState = flows.stream()
                .collect(Collectors.groupingBy(f -> f.state() == null ? "UNKNOWN" : f.state(),
                        TreeMap::new, Collectors.counting()));
        return new FlowCounts(flows.size(), byState);
    }
}
