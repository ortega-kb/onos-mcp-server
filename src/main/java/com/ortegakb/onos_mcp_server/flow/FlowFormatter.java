package com.ortegakb.onos_mcp_server.flow;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;

// Renders ONOS selectors/treatments as compact one-liners, e.g.
// "ETH_TYPE=0x800, IPV4_DST=10.0.0.2/32" and "L2MODIFICATION:VLAN_ID=10, OUTPUT=2".
// The same "TYPE=value" syntax is accepted by add-flow.
public final class FlowFormatter {

    private FlowFormatter() {
    }

    public static String selector(OnosFlow.Selector selector) {
        if (selector == null || selector.criteria() == null || selector.criteria().isEmpty()) {
            return "ANY";
        }
        return join(selector.criteria());
    }

    public static String treatment(OnosFlow.Treatment treatment) {
        if (treatment == null) {
            return "DROP";
        }
        List<String> parts = new ArrayList<>();
        if (treatment.instructions() != null && !treatment.instructions().isEmpty()) {
            parts.add(join(treatment.instructions()));
        }
        if (treatment.deferred() != null && !treatment.deferred().isEmpty()) {
            parts.add("DEFERRED[" + join(treatment.deferred()) + "]");
        }
        if (Boolean.TRUE.equals(treatment.clearDeferred())) {
            parts.add("CLEAR_DEFERRED");
        }
        return parts.isEmpty() ? "DROP" : String.join(", ", parts);
    }

    static String join(List<Map<String, Object>> entries) {
        return entries.stream().map(FlowFormatter::entry).collect(Collectors.joining(", "));
    }

    static String entry(Map<String, Object> entry) {
        Object type = entry.getOrDefault("type", "?");
        Object subtype = entry.get("subtype");
        String name = subtype == null ? String.valueOf(type) : type + ":" + subtype;
        List<Map.Entry<String, Object>> values = entry.entrySet().stream()
                .filter(e -> !"type".equals(e.getKey()) && !"subtype".equals(e.getKey()) && e.getValue() != null)
                .toList();
        if (values.isEmpty()) {
            return "NOACTION".equals(name) ? "DROP" : name;
        }
        if (values.size() == 1) {
            return name + "=" + values.getFirst().getValue();
        }
        return name + values.stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(", ", "(", ")"));
    }
}
