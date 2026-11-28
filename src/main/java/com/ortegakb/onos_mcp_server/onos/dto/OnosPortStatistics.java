package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosPortStatistics(String device, List<Port> ports) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Port(
            String port,
            long packetsReceived,
            long packetsSent,
            long bytesReceived,
            long bytesSent,
            long packetsRxDropped,
            long packetsTxDropped,
            long packetsRxErrors,
            long packetsTxErrors,
            long durationSec) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosPortStatistics> statistics) {
    }
}
