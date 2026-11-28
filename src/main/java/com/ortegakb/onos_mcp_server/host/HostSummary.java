package com.ortegakb.onos_mcp_server.host;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosHost;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record HostSummary(
        String id,
        String mac,
        String vlan,
        List<String> ips,
        List<String> locations,
        boolean configured,
        boolean suspended) {

    public static HostSummary from(OnosHost host) {
        List<String> locations = host.locations() == null ? List.of()
                : host.locations().stream().map(l -> l.elementId() + "/" + l.port()).toList();
        return new HostSummary(host.id(), host.mac(), host.vlan(), host.ipAddresses(), locations,
                host.configured(), host.suspended());
    }
}
