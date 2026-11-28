package com.ortegakb.onos_mcp_server.flow;

public record FlowCreated(String deviceId, String flowId, int priority, String selector, String treatment, String note) {
}
