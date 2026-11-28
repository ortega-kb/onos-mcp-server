package com.ortegakb.onos_mcp_server.onos.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosTopology(Long time, int devices, int links, int clusters) {
}
