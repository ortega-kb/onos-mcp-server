package com.ortegakb.onos_mcp_server.device;

import java.util.Comparator;
import java.util.List;

import com.ortegakb.onos_mcp_server.config.CacheConfig;
import com.ortegakb.onos_mcp_server.flow.FlowCounts;
import com.ortegakb.onos_mcp_server.flow.FlowService;
import com.ortegakb.onos_mcp_server.onos.OnosException;
import com.ortegakb.onos_mcp_server.onos.client.OnosDeviceClient;
import com.ortegakb.onos_mcp_server.onos.dto.OnosDevice;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPort;
import com.ortegakb.onos_mcp_server.support.ParallelCalls;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final OnosDeviceClient client;
    private final FlowService flows;
    private final ParallelCalls parallel;

    @Cacheable(CacheConfig.DEVICES)
    public List<OnosDevice> listAll() {
        OnosDevice.Listing listing = client.list();
        if (listing == null || listing.devices() == null) {
            return List.of();
        }
        return listing.devices().stream()
                .sorted(Comparator.comparing(OnosDevice::id, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public DeviceDetail detail(String id) {
        var device = parallel.submit(() -> client.get(id));
        var ports = parallel.submit(() -> client.ports(id));
        var deviceFlows = parallel.submit(() -> flows.list(id, null));
        try {
            OnosPort.Listing portListing = ParallelCalls.await(ports);
            List<PortSummary> portSummaries = portListing == null || portListing.ports() == null
                    ? List.of()
                    : portListing.ports().stream().map(PortSummary::from).toList();
            return DeviceDetail.from(ParallelCalls.await(device), portSummaries,
                    FlowCounts.of(ParallelCalls.await(deviceFlows)));
        }
        catch (OnosException.NotFound e) {
            throw new OnosException.NotFound("Device '" + id + "' not found in ONOS.",
                    "Call list-devices to get valid device IDs.");
        }
    }
}
