package com.ortegakb.onos_mcp_server.host;

import java.util.Locale;

import com.ortegakb.onos_mcp_server.onos.dto.OnosHost;
import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.support.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HostTools {

    private final HostService hosts;

    @McpTool(name = "list-hosts", title = "List end hosts",
            description = "List end hosts discovered by ONOS with their MAC, VLAN, IP addresses and attachment points ('deviceId/port').",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<HostSummary> listHosts(
            @McpToolParam(required = false, description = "Only hosts attached to this device, e.g. 'of:0000000000000001'") String deviceId,
            @McpToolParam(required = false, description = "Only hosts having this IP address") String ip,
            @McpToolParam(required = false, description = "Only hosts having this MAC address") String mac,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 100, max 500)") Integer limit) {
        String device = deviceId == null || deviceId.isBlank() ? null : OnosIds.deviceId(deviceId);
        String wantedIp = ip == null || ip.isBlank() ? null : ip.trim();
        String wantedMac = mac == null || mac.isBlank() ? null : mac.trim().toUpperCase(Locale.ROOT);
        var matching = hosts.listAll().stream()
                .filter(h -> device == null || attachedTo(h, device))
                .filter(h -> wantedIp == null || (h.ipAddresses() != null && h.ipAddresses().contains(wantedIp)))
                .filter(h -> wantedMac == null || wantedMac.equalsIgnoreCase(h.mac()))
                .map(HostSummary::from)
                .toList();
        return Page.of(matching, offset, limit, 100, 500);
    }

    @McpTool(name = "get-host", title = "Get a host",
            description = "Details of one end host: MAC, VLAN, IP addresses and attachment points.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public HostSummary getHost(
            @McpToolParam(description = "Host ID 'MAC/VLAN' (e.g. '00:00:00:00:00:01/None') or a bare MAC") String id) {
        return HostSummary.from(hosts.get(OnosIds.hostId(id)));
    }

    private static boolean attachedTo(OnosHost host, String deviceId) {
        return host.locations() != null && host.locations().stream().anyMatch(l -> deviceId.equals(l.elementId()));
    }
}
