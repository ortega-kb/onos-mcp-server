package com.ortegakb.onos_mcp_server.device;

import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.support.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeviceTools {

    private final DeviceService devices;

    @McpTool(name = "list-devices", title = "List network devices",
            description = "List the devices (switches, routers...) managed by ONOS: ID, name, availability, role, vendor, software and management address.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<DeviceSummary> listDevices(
            @McpToolParam(required = false, description = "true: only reachable devices, false: only unreachable ones") Boolean available,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 100, max 500)") Integer limit) {
        var matching = devices.listAll().stream()
                .filter(d -> available == null || d.available() == available)
                .map(DeviceSummary::from)
                .toList();
        return Page.of(matching, offset, limit, 100, 500);
    }

    @McpTool(name = "get-device", title = "Get a device",
            description = "Details of one device: hardware/software, annotations, every port (state, speed, name, MAC) and its flow count per state.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public DeviceDetail getDevice(
            @McpToolParam(description = "Device ID, e.g. 'of:0000000000000001'") String id) {
        return devices.detail(OnosIds.deviceId(id));
    }
}
