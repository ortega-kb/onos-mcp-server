package com.ortegakb.onos_mcp_server.topology;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.ortegakb.onos_mcp_server.application.ApplicationService;
import com.ortegakb.onos_mcp_server.config.CacheConfig;
import com.ortegakb.onos_mcp_server.device.DeviceService;
import com.ortegakb.onos_mcp_server.flow.FlowCounts;
import com.ortegakb.onos_mcp_server.flow.FlowService;
import com.ortegakb.onos_mcp_server.host.HostService;
import com.ortegakb.onos_mcp_server.onos.OnosException;
import com.ortegakb.onos_mcp_server.onos.client.OnosTopologyClient;
import com.ortegakb.onos_mcp_server.onos.dto.OnosApplication;
import com.ortegakb.onos_mcp_server.onos.dto.OnosDevice;
import com.ortegakb.onos_mcp_server.onos.dto.OnosHost;
import com.ortegakb.onos_mcp_server.onos.dto.OnosIntent;
import com.ortegakb.onos_mcp_server.onos.dto.OnosLink;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPath;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPortStatistics;
import com.ortegakb.onos_mcp_server.onos.dto.OnosTopology;
import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.support.ParallelCalls;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TopologyService {

    private final OnosTopologyClient client;
    private final DeviceService devices;
    private final HostService hosts;
    private final FlowService flows;
    private final ApplicationService applications;
    private final ParallelCalls parallel;

    public NetworkSummary summary() {
        var topology = parallel.submit(client::topology);
        var deviceList = parallel.submit(devices::listAll);
        var hostList = parallel.submit(hosts::listAll);
        var linkList = parallel.submit(this::links);
        var flowList = parallel.submit(() -> flows.list(null, null));
        var appList = parallel.submit(applications::listAll);

        List<OnosDevice> allDevices = ParallelCalls.await(deviceList);
        List<String> unavailable = allDevices.stream().filter(d -> !d.available()).map(OnosDevice::id).toList();
        List<OnosLink> allLinks = ParallelCalls.await(linkList);
        Map<String, Long> linksByState = allLinks.stream()
                .collect(Collectors.groupingBy(l -> l.state() == null ? "UNKNOWN" : l.state(), TreeMap::new, Collectors.counting()));
        OnosTopology topo = ParallelCalls.await(topology);
        List<String> active = ParallelCalls.await(appList).stream()
                .filter(a -> "ACTIVE".equals(a.state()))
                .map(OnosApplication::name)
                .toList();

        return new NetworkSummary(
                new NetworkSummary.Devices(allDevices.size(), allDevices.size() - unavailable.size(), unavailable),
                ParallelCalls.await(hostList).size(),
                new NetworkSummary.Links(allLinks.size(), linksByState),
                topo == null ? 0 : topo.clusters(),
                FlowCounts.of(ParallelCalls.await(flowList)),
                active);
    }

    @Cacheable(CacheConfig.LINKS)
    public List<OnosLink> links() {
        OnosLink.Listing listing = client.links();
        return listing == null || listing.links() == null ? List.of() : List.copyOf(listing.links());
    }

    public PathResult paths(String src, String dst) {
        PathResult.Endpoint from = resolve(src);
        PathResult.Endpoint to = resolve(dst);
        if (from.deviceId().equals(to.deviceId())) {
            return new PathResult(from, to, "Both endpoints are attached to the same device; no inter-switch path is needed.", List.of());
        }
        OnosPath.Listing listing;
        try {
            listing = client.paths(from.deviceId(), to.deviceId());
        }
        catch (OnosException.NotFound e) {
            throw new OnosException.NotFound("No such device: " + from.deviceId() + " or " + to.deviceId() + ".",
                    "Call list-devices to get valid device IDs.");
        }
        List<PathResult.Path> paths = listing == null || listing.paths() == null ? List.of()
                : listing.paths().stream().map(PathResult.Path::from).toList();
        String note = paths.isEmpty() ? "ONOS knows no path between these devices: check links with list-links." : null;
        return new PathResult(from, to, note, paths);
    }

    public List<PortStats> portStatistics(String deviceId) {
        OnosPortStatistics.Listing listing;
        try {
            listing = deviceId == null ? client.portStatistics() : client.portStatistics(deviceId);
        }
        catch (OnosException.NotFound e) {
            throw new OnosException.NotFound("Device '" + deviceId + "' not found in ONOS.",
                    "Call list-devices to get valid device IDs.");
        }
        if (listing == null || listing.statistics() == null) {
            return List.of();
        }
        return listing.statistics().stream()
                .filter(s -> s.ports() != null)
                .flatMap(s -> s.ports().stream().map(p -> PortStats.from(s.device(), p)))
                .toList();
    }

    public List<OnosIntent> intents() {
        OnosIntent.Listing listing = client.intents();
        return listing == null || listing.intents() == null ? List.of() : listing.intents();
    }

    // Hosts are resolved to the device/port they are attached to: ONOS computes
    // paths between infrastructure devices.
    private PathResult.Endpoint resolve(String value) {
        if (OnosIds.isDeviceId(value)) {
            return new PathResult.Endpoint(value, value.trim(), null);
        }
        OnosHost host = hosts.get(OnosIds.hostId(value));
        if (host.locations() == null || host.locations().isEmpty()) {
            throw new OnosException.NotFound("Host '" + host.id() + "' has no known location.",
                    "ONOS has not seen it on any edge port yet.");
        }
        OnosHost.Location location = host.locations().getFirst();
        return new PathResult.Endpoint(value, location.elementId(), location.elementId() + "/" + location.port());
    }
}
