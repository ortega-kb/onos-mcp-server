package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OnosFlowPost(
        int priority,
        int timeout,
        @JsonProperty("isPermanent") boolean permanent,
        String deviceId,
        Treatment treatment,
        Selector selector) {

    public record Treatment(List<Map<String, Object>> instructions) {
    }

    public record Selector(List<Map<String, Object>> criteria) {
    }
}
