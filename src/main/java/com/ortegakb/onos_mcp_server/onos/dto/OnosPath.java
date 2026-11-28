package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosPath(double cost, List<OnosLink> links) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosPath> paths) {
    }
}
