package com.ortegakb.onos_mcp_server.flow;

import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.support.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FlowTools {

    private final FlowService flows;

    @McpTool(name = "list-flows", title = "List flow rules",
            description = """
                    List flow rules installed by ONOS, sorted by device, table and descending priority. \
                    Selector and treatment are rendered as 'TYPE=value' lists (e.g. 'ETH_TYPE=0x800, IPV4_DST=10.0.0.2/32' -> 'OUTPUT=2'). \
                    Always filter by deviceId and/or appId on large networks; check 'hasMore' and page with offset.""",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<FlowSummary> listFlows(
            @McpToolParam(required = false, description = "Only flows of this device, e.g. 'of:0000000000000001'") String deviceId,
            @McpToolParam(required = false, description = "Only flows installed by this application, e.g. 'org.onosproject.fwd'") String appId,
            @McpToolParam(required = false, description = "Only flows in this state") FlowState state,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 50, max 500)") Integer limit) {
        String device = deviceId == null || deviceId.isBlank() ? null : OnosIds.deviceId(deviceId);
        String app = appId == null || appId.isBlank() ? null : OnosIds.appName(appId);
        var matching = flows.list(device, app).stream()
                .filter(f -> state == null || state.name().equals(f.state()))
                .map(FlowSummary::from)
                .toList();
        return Page.of(matching, offset, limit, 50, 500);
    }
}
