package com.ortegakb.onos_mcp_server.device;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPort;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PortSummary(String port, String name, boolean enabled, String type, Long speedMbps, String mac) {

    public static PortSummary from(OnosPort port) {
        Map<String, String> annotations = port.annotations() == null ? Map.of() : port.annotations();
        return new PortSummary(port.port(), annotations.get("portName"), port.enabled(), port.type(),
                port.portSpeed(), annotations.get("portMac"));
    }
}
