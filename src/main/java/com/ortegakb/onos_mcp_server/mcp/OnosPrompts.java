package com.ortegakb.onos_mcp_server.mcp;

import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.stereotype.Component;

@Component
public class OnosPrompts {

    public static final String DIAGNOSE_CONNECTIVITY = "diagnose-host-connectivity";
    public static final String AUDIT_DEVICE_FLOWS = "audit-device-flows";

    @McpPrompt(name = DIAGNOSE_CONNECTIVITY, title = "Diagnose connectivity between two hosts",
            description = "Step-by-step investigation of why two hosts cannot reach each other.")
    public String diagnoseHostConnectivity(
            @McpArg(name = "srcHost", description = "Source host ID 'MAC/VLAN' or MAC", required = true) String srcHost,
            @McpArg(name = "dstHost", description = "Destination host ID 'MAC/VLAN' or MAC", required = true) String dstHost) {
        return """
                Diagnose the connectivity between host %1$s and host %2$s in the ONOS-managed network.

                1. Call network-summary: note unreachable devices, links that are not ACTIVE, FAILED flows, \
                and whether a forwarding application (e.g. org.onosproject.fwd) or intents are active.
                2. Call get-host for both hosts: confirm ONOS knows them and note their attachment points.
                3. Call find-paths src=%1$s dst=%2$s: check that a path exists.
                4. For each device on the path, call list-flows with its deviceId: look for a rule that forwards \
                the traffic, a higher-priority DROP rule, or rules stuck in PENDING_ADD / FAILED.
                5. Call get-port-statistics onlyProblems=true for those devices: look for drops or errors.
                6. Conclude with the most likely root cause and a concrete fix. Do not change anything \
                (add-flow, delete-flow, activate/deactivate) without asking me first.
                """.formatted(srcHost, dstHost);
    }

    @McpPrompt(name = AUDIT_DEVICE_FLOWS, title = "Audit the flow table of a device",
            description = "Review the flow rules of one device for conflicts, shadowed rules and failures.")
    public String auditDeviceFlows(
            @McpArg(name = "deviceId", description = "Device ID, e.g. of:0000000000000001", required = true) String deviceId) {
        return """
                Audit the flow table of device %1$s.

                1. Call get-device id=%1$s for its ports and flow counts per state.
                2. Call list-flows deviceId=%1$s (page with offset while hasMore is true).
                3. Report: flows not in ADDED state, rules shadowed by a higher-priority rule with a broader \
                match, overlapping rules with conflicting actions, output to ports that are disabled or do not \
                exist, and which applications own the rules.
                4. Suggest clean-ups but do not delete anything without my confirmation.
                """.formatted(deviceId);
    }
}
