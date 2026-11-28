package com.ortegakb.onos_mcp_server.topology;

import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.support.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TopologyTools {

    private final TopologyService topology;

    @McpTool(name = "network-summary", title = "Network summary",
            description = """
                    One-call overview of the network: device count (and unreachable devices), hosts, links by state, \
                    topology clusters, flow rules by state and active applications. Start here before drilling down.""",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public NetworkSummary networkSummary() {
        return topology.summary();
    }

    @McpTool(name = "list-links", title = "List links",
            description = "List infrastructure links between devices as 'deviceId/port' pairs, with type and state.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<LinkSummary> listLinks(
            @McpToolParam(required = false, description = "Only links starting or ending on this device") String deviceId,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 100, max 1000)") Integer limit) {
        String device = deviceId == null || deviceId.isBlank() ? null : OnosIds.deviceId(deviceId);
        var matching = topology.links().stream()
                .filter(l -> device == null
                        || (l.src() != null && device.equals(l.src().device()))
                        || (l.dst() != null && device.equals(l.dst().device())))
                .map(LinkSummary::from)
                .toList();
        return Page.of(matching, offset, limit, 100, 1000);
    }

    @McpTool(name = "find-paths", title = "Find paths",
            description = """
                    Shortest paths computed by ONOS between two endpoints. Each endpoint is a device ID or a host ID/MAC; \
                    hosts are resolved to the device they are attached to.""",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public PathResult findPaths(
            @McpToolParam(description = "Source: device ID ('of:...') or host ID / MAC") String src,
            @McpToolParam(description = "Destination: device ID ('of:...') or host ID / MAC") String dst) {
        return topology.paths(src, dst);
    }

    @McpTool(name = "get-port-statistics", title = "Port statistics",
            description = "Per-port packet/byte counters with drops and errors. Use onlyProblems=true to find faulty ports quickly.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<PortStats> getPortStatistics(
            @McpToolParam(required = false, description = "Only ports of this device") String deviceId,
            @McpToolParam(required = false, description = "Only ports with drops or errors (default false)") Boolean onlyProblems,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 100, max 1000)") Integer limit) {
        String device = deviceId == null || deviceId.isBlank() ? null : OnosIds.deviceId(deviceId);
        var matching = topology.portStatistics(device).stream()
                .filter(s -> !Boolean.TRUE.equals(onlyProblems) || s.hasProblems())
                .toList();
        return Page.of(matching, offset, limit, 100, 1000);
    }

    @McpTool(name = "list-intents", title = "List intents",
            description = "List ONOS intents (high-level connectivity requests such as HostToHostIntent) with their state.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<IntentSummary> listIntents(
            @McpToolParam(required = false, description = "Only intents of this application, e.g. 'org.onosproject.ifwd'") String appId,
            @McpToolParam(required = false, description = "Only intents in this state, e.g. INSTALLED, FAILED, WITHDRAWN") String state,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 100, max 500)") Integer limit) {
        var matching = topology.intents().stream()
                .filter(i -> appId == null || appId.isBlank() || appId.trim().equals(i.appId()))
                .filter(i -> state == null || state.isBlank() || state.trim().equalsIgnoreCase(i.state()))
                .map(IntentSummary::from)
                .toList();
        return Page.of(matching, offset, limit, 100, 500);
    }
}
