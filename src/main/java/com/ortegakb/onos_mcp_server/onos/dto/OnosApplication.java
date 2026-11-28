package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosApplication(
        String name,
        Integer id,
        String version,
        String category,
        String description,
        String readme,
        String origin,
        String url,
        String state,
        List<String> features,
        List<String> permissions,
        List<String> requiredApps) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosApplication> applications) {
    }
}
