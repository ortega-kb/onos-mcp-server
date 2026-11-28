package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosLink(ConnectPoint src, ConnectPoint dst, String type, String state) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConnectPoint(String device, String port) {
        @Override
        public String toString() {
            return device + "/" + port;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosLink> links) {
    }
}
