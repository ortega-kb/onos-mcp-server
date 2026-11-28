package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosIntent(String type, String id, String key, String appId, String state, List<String> resources) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosIntent> intents) {
    }
}
