package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosPort(
        String element,
        String port,
        @JsonProperty("isEnabled") boolean enabled,
        String type,
        Long portSpeed,
        Map<String, String> annotations) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(String id, List<OnosPort> ports) {
    }
}
