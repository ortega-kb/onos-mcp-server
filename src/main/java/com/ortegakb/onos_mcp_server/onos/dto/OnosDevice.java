package com.ortegakb.onos_mcp_server.onos.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OnosDevice(
        String id,
        String type,
        boolean available,
        String role,
        String mfr,
        String hw,
        String sw,
        String serial,
        String driver,
        String chassisId,
        String lastUpdate,
        String humanReadableLastUpdate,
        Map<String, String> annotations) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Listing(List<OnosDevice> devices) {
    }
}
