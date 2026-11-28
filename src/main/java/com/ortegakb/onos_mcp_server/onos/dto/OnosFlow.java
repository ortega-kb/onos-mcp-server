package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// Criteria and instructions are kept as maps: ONOS uses a different field per type
// (port, ethType, ip, mac, vlanId, ...), a fixed record would silently drop most of them.
@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosFlow(
        String id,
        String deviceId,
        String appId,
        String state,
        int priority,
        int timeout,
        @JsonProperty("isPermanent") boolean permanent,
        String tableId,
        String groupId,
        long life,
        long packets,
        long bytes,
        String liveType,
        Long lastSeen,
        Treatment treatment,
        Selector selector) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Treatment(
            List<Map<String, Object>> instructions,
            List<Map<String, Object>> deferred,
            Boolean clearDeferred) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Selector(List<Map<String, Object>> criteria) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosFlow> flows) {
    }
}
