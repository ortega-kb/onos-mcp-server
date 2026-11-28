package com.ortegakb.onos_mcp_server.device;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosDevice;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DeviceSummary(
        String id,
        String name,
        String type,
        boolean available,
        String role,
        String mfr,
        String hw,
        String sw,
        String driver,
        String managementAddress,
        String protocol) {

    public static DeviceSummary from(OnosDevice device) {
        Map<String, String> annotations = device.annotations() == null ? Map.of() : device.annotations();
        return new DeviceSummary(device.id(), annotations.get("name"), device.type(), device.available(),
                device.role(), device.mfr(), device.hw(), device.sw(), device.driver(),
                annotations.get("managementAddress"), annotations.get("protocol"));
    }
}
