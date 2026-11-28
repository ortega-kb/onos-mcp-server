package com.ortegakb.onos_mcp_server.flow;

import java.util.List;
import java.util.Map;

import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;
import com.ortegakb.onos_mcp_server.support.InvalidArgumentException;
import com.ortegakb.onos_mcp_server.support.OnosIds;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "onos.mcp", name = "read-only", havingValue = "false", matchIfMissing = true)
public class FlowAdminTools {

    private static final int DEFAULT_PRIORITY = 40000;

    private final FlowService flows;

    @McpTool(name = "add-flow", title = "Add a flow rule",
            description = "Install a flow rule on a device. Match criteria and actions use the 'TYPE=value' syntax. "
                    + "Prerequisites are added automatically (e.g. IPV4_DST adds ETH_TYPE=0x0800, TCP_DST adds IP_PROTO=6). "
                    + "Supported criteria: " + FlowRuleParser.SUPPORTED_CRITERIA + ". "
                    + "Supported actions: " + FlowRuleParser.SUPPORTED_INSTRUCTIONS + ". "
                    + "Returns the new flow ID, usable with delete-flow.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false, openWorldHint = false))
    public FlowCreated addFlow(
            @McpToolParam(description = "Target device, e.g. 'of:0000000000000001'") String deviceId,
            @McpToolParam(description = "Match criteria, e.g. [\"IN_PORT=1\", \"IPV4_DST=10.0.0.2\"]") List<String> match,
            @McpToolParam(description = "Actions, e.g. [\"OUTPUT=2\"] or [\"DROP\"]") List<String> actions,
            @McpToolParam(required = false, description = "Priority 0-65535 (default 40000); higher wins") Integer priority,
            @McpToolParam(required = false, description = "Keep the flow until deleted (default true)") Boolean permanent,
            @McpToolParam(required = false, description = "Idle timeout in seconds, required when permanent=false") Integer timeoutSec,
            @McpToolParam(required = false, description = "Owning ONOS application (default: ONOS REST app)") String appId) {
        String device = OnosIds.deviceId(deviceId);
        String app = appId == null || appId.isBlank() ? null : OnosIds.appName(appId);
        int prio = priority == null ? DEFAULT_PRIORITY : priority;
        if (prio < 0 || prio > 65535) {
            throw new InvalidArgumentException("priority must be between 0 and 65535 (got " + prio + ").", "Omit it to use 40000.");
        }
        boolean isPermanent = permanent == null || permanent;
        int timeout = timeoutSec == null ? 0 : timeoutSec;
        if (!isPermanent && (timeout < 1 || timeout > 65535)) {
            throw new InvalidArgumentException("A non-permanent flow needs timeoutSec between 1 and 65535.",
                    "Set timeoutSec, or permanent=true.");
        }
        List<Map<String, Object>> criteria = FlowRuleParser.criteria(match);
        List<Map<String, Object>> instructions = FlowRuleParser.instructions(actions);

        String flowId = flows.create(device, app, prio, isPermanent, timeout, criteria, instructions);
        return new FlowCreated(device, flowId, prio,
                FlowFormatter.selector(new OnosFlow.Selector(criteria)),
                FlowFormatter.treatment(new OnosFlow.Treatment(instructions, null, null)),
                "Submitted (PENDING_ADD). Check its state with list-flows deviceId=" + device + ".");
    }

    @McpTool(name = "delete-flow", title = "Delete a flow rule",
            description = "Remove one flow rule from a device. Traffic it was handling falls back to lower-priority rules.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = true, openWorldHint = false))
    public FlowDeleted deleteFlow(
            @McpToolParam(description = "Device holding the flow, e.g. 'of:0000000000000001'") String deviceId,
            @McpToolParam(description = "Flow ID as returned by list-flows or add-flow") String flowId) {
        String device = OnosIds.deviceId(deviceId);
        String id = OnosIds.flowId(flowId);
        flows.delete(device, id);
        return new FlowDeleted(device, id, "Removal requested (PENDING_REMOVE).");
    }
}
