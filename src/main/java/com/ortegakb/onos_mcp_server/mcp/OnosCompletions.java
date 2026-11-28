package com.ortegakb.onos_mcp_server.mcp;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import com.ortegakb.onos_mcp_server.device.DeviceService;
import com.ortegakb.onos_mcp_server.host.HostService;
import com.ortegakb.onos_mcp_server.onos.dto.OnosDevice;
import com.ortegakb.onos_mcp_server.onos.dto.OnosHost;
import io.modelcontextprotocol.spec.McpSchema.CompleteRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpComplete;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class OnosCompletions {

    private static final int MAX_VALUES = 100;

    private final DeviceService devices;
    private final HostService hosts;

    @McpComplete(uri = "onos://devices/{deviceId}")
    public List<String> deviceResource(CompleteRequest.CompleteArgument argument) {
        return deviceIds(argument.value());
    }

    @McpComplete(prompt = OnosPrompts.AUDIT_DEVICE_FLOWS)
    public List<String> auditDeviceFlows(CompleteRequest.CompleteArgument argument) {
        return deviceIds(argument.value());
    }

    @McpComplete(prompt = OnosPrompts.DIAGNOSE_CONNECTIVITY)
    public List<String> diagnoseConnectivity(CompleteRequest.CompleteArgument argument) {
        return matching(hosts.listAll(), OnosHost::id, argument.value());
    }

    private List<String> deviceIds(String prefix) {
        return matching(devices.listAll(), OnosDevice::id, prefix);
    }

    private static <T> List<String> matching(List<T> items, Function<T, String> id, String typed) {
        String needle = typed == null ? "" : typed.toLowerCase(Locale.ROOT);
        return items.stream()
                .map(id)
                .filter(v -> v != null && v.toLowerCase(Locale.ROOT).contains(needle))
                .limit(MAX_VALUES)
                .toList();
    }
}
