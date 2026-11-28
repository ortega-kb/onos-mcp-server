package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosHost(
        String id,
        String mac,
        String vlan,
        String innerVlan,
        String outerTpid,
        boolean configured,
        boolean suspended,
        List<String> ipAddresses,
        List<Location> locations) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Location(String elementId, String port) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosHost> hosts) {
    }
}
