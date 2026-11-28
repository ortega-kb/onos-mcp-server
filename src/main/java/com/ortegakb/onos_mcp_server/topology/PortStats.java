package com.ortegakb.onos_mcp_server.topology;

import com.ortegakb.onos_mcp_server.onos.dto.OnosPortStatistics;

public record PortStats(
        String device,
        String port,
        long rxPackets,
        long txPackets,
        long rxBytes,
        long txBytes,
        long rxDropped,
        long txDropped,
        long rxErrors,
        long txErrors,
        long durationSec) {

    public static PortStats from(String device, OnosPortStatistics.Port p) {
        return new PortStats(device, p.port(), p.packetsReceived(), p.packetsSent(), p.bytesReceived(),
                p.bytesSent(), p.packetsRxDropped(), p.packetsTxDropped(), p.packetsRxErrors(),
                p.packetsTxErrors(), p.durationSec());
    }

    public boolean hasProblems() {
        return rxDropped + txDropped + rxErrors + txErrors > 0;
    }
}
