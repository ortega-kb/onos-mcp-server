package com.ortegakb.onos_mcp_server.mcp;

import java.util.List;

import com.ortegakb.onos_mcp_server.application.ApplicationService;
import com.ortegakb.onos_mcp_server.application.ApplicationSummary;
import com.ortegakb.onos_mcp_server.device.DeviceService;
import com.ortegakb.onos_mcp_server.device.DeviceSummary;
import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.topology.LinkSummary;
import com.ortegakb.onos_mcp_server.topology.NetworkSummary;
import com.ortegakb.onos_mcp_server.topology.TopologyService;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;


@Component
public class OnosResources {

    private final TopologyService topology;
    private final DeviceService devices;
    private final ApplicationService applications;
    private final JsonMapper json;

    public OnosResources(TopologyService topology, DeviceService devices, ApplicationService applications,
            @Qualifier("mcpServerJsonMapper") JsonMapper json) {
        this.topology = topology;
        this.devices = devices;
        this.applications = applications;
        this.json = json;
    }

    public record TopologySnapshot(NetworkSummary summary, List<LinkSummary> links) {
    }

    @McpResource(uri = "onos://topology", name = "topology", title = "Network topology",
            description = "Network summary plus every infrastructure link.", mimeType = "application/json")
    public String topology() {
        var links = topology.links().stream().map(LinkSummary::from).toList();
        return json.writeValueAsString(new TopologySnapshot(topology.summary(), links));
    }

    @McpResource(uri = "onos://devices", name = "devices", title = "Devices",
            description = "Every device managed by ONOS (compact view).", mimeType = "application/json")
    public String devices() {
        return json.writeValueAsString(devices.listAll().stream().map(DeviceSummary::from).toList());
    }

    @McpResource(uri = "onos://devices/{deviceId}", name = "device", title = "Device detail",
            description = "One device with its ports and flow counts.", mimeType = "application/json")
    public String device(String deviceId) {
        return json.writeValueAsString(devices.detail(OnosIds.deviceId(deviceId)));
    }

    @McpResource(uri = "onos://applications/active", name = "active-applications", title = "Active applications",
            description = "Applications currently active on the controller.", mimeType = "application/json")
    public String activeApplications() {
        return json.writeValueAsString(applications.listAll().stream()
                .filter(a -> "ACTIVE".equals(a.state()))
                .map(ApplicationSummary::from)
                .toList());
    }
}
