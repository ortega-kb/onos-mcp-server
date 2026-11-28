package com.ortegakb.onos_mcp_server.flow;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.ortegakb.onos_mcp_server.onos.OnosException;
import com.ortegakb.onos_mcp_server.onos.client.OnosFlowClient;
import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;
import com.ortegakb.onos_mcp_server.onos.dto.OnosFlowPost;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FlowService {

    private static final Comparator<OnosFlow> ORDER = Comparator
            .comparing(OnosFlow::deviceId, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(OnosFlow::tableId, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(OnosFlow::priority, Comparator.reverseOrder())
            .thenComparing(OnosFlow::id, Comparator.nullsLast(Comparator.naturalOrder()));

    private final OnosFlowClient client;

    // Picks the narrowest ONOS endpoint for the filters, so ONOS does the heavy lifting.
    public List<OnosFlow> list(String deviceId, String appId) {
        OnosFlow.Listing listing;
        if (deviceId != null) {
            try {
                listing = client.listByDevice(deviceId);
            }
            catch (OnosException.NotFound e) {
                throw new OnosException.NotFound("Device '" + deviceId + "' not found in ONOS.",
                        "Call list-devices to get valid device IDs.");
            }
        }
        else if (appId != null) {
            try {
                listing = client.listByApplication(appId);
            }
            catch (OnosException.NotFound e) {
                return List.of();
            }
        }
        else {
            listing = client.list();
        }
        if (listing == null || listing.flows() == null) {
            return List.of();
        }
        return listing.flows().stream()
                .filter(f -> appId == null || appId.equals(f.appId()))
                .sorted(ORDER)
                .toList();
    }

    public String create(String deviceId, String appId, int priority, boolean permanent, int timeoutSec,
            List<Map<String, Object>> criteria, List<Map<String, Object>> instructions) {
        OnosFlowPost body = new OnosFlowPost(priority, permanent ? 0 : timeoutSec, permanent, deviceId,
                new OnosFlowPost.Treatment(instructions), new OnosFlowPost.Selector(criteria));
        ResponseEntity<Void> response;
        try {
            response = client.create(deviceId, appId, body);
        }
        catch (OnosException.NotFound e) {
            throw new OnosException.NotFound("Device '" + deviceId + "' not found in ONOS.",
                    "Call list-devices to get valid device IDs.");
        }
        return flowIdFrom(response.getHeaders().getLocation());
    }

    public void delete(String deviceId, String flowId) {
        try {
            client.delete(deviceId, flowId);
        }
        catch (OnosException.NotFound e) {
            throw new OnosException.NotFound("Flow '" + flowId + "' not found on device '" + deviceId + "'.",
                    "Call list-flows with this deviceId to get valid flow IDs.");
        }
    }

    // Location: http://<onos>/onos/v1/flows/<deviceId>/<flowId>
    static String flowIdFrom(URI location) {
        if (location == null || location.getPath() == null) {
            return null;
        }
        String path = location.getPath();
        String id = path.substring(path.lastIndexOf('/') + 1);
        return id.isEmpty() ? null : id;
    }
}
