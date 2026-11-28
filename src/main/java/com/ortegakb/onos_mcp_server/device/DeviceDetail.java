package com.ortegakb.onos_mcp_server.device;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.flow.FlowCounts;
import com.ortegakb.onos_mcp_server.onos.dto.OnosDevice;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record DeviceDetail(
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
        Map<String, String> annotations,
        List<PortSummary> ports,
        FlowCounts flows) {

    public static DeviceDetail from(OnosDevice device, List<PortSummary> ports, FlowCounts flows) {
        return new DeviceDetail(device.id(), device.type(), device.available(), device.role(), device.mfr(),
                device.hw(), device.sw(), device.serial(), device.driver(), device.chassisId(),
                device.humanReadableLastUpdate(), device.annotations(), ports, flows);
    }
}
