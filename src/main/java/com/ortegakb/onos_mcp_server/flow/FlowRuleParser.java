package com.ortegakb.onos_mcp_server.flow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.ortegakb.onos_mcp_server.support.InvalidArgumentException;

// Turns "TYPE=value" strings written by the model into ONOS criterion / instruction JSON.
// Each criterion type maps to a different ONOS field name, which a model cannot guess.
public final class FlowRuleParser {

    public static final String SUPPORTED_CRITERIA = "IN_PORT, ETH_TYPE (0x0800|IPV4|ARP|IPV6|LLDP), ETH_SRC, ETH_DST, "
            + "VLAN_VID, VLAN_PCP, IP_PROTO (number|TCP|UDP|ICMP), IPV4_SRC, IPV4_DST, IPV6_SRC, IPV6_DST, "
            + "TCP_SRC, TCP_DST, UDP_SRC, UDP_DST, IP_DSCP, ICMPV4_TYPE, ICMPV4_CODE";
    public static final String SUPPORTED_INSTRUCTIONS = "OUTPUT=<port|CONTROLLER|FLOOD|NORMAL|IN_PORT|ALL|LOCAL>, "
            + "DROP, TABLE=<id>, SET_VLAN=<id>, POP_VLAN, SET_ETH_SRC=<mac>, SET_ETH_DST=<mac>";

    private static final Pattern MAC = Pattern.compile("^(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$");
    private static final Pattern IPV4_PREFIX = Pattern.compile("^\\d{1,3}(?:\\.\\d{1,3}){3}/\\d{1,2}$");
    private static final Pattern IPV6_PREFIX = Pattern.compile("^[0-9A-Fa-f:.]+/\\d{1,3}$");
    private static final Set<String> LOGICAL_PORTS = Set.of("CONTROLLER", "FLOOD", "NORMAL", "IN_PORT", "ALL", "LOCAL");
    private static final Map<String, String> ETH_TYPES = Map.of(
            "IPV4", "0x0800", "ARP", "0x0806", "IPV6", "0x86dd", "LLDP", "0x88cc", "VLAN", "0x8100");
    private static final Map<String, Integer> IP_PROTOS = Map.of("ICMP", 1, "TCP", 6, "UDP", 17, "ICMPV6", 58);

    private FlowRuleParser() {
    }

    private record Spec(String type, String value) {
        static Spec parse(String raw) {
            String text = raw == null ? "" : raw.trim();
            int eq = text.indexOf('=');
            int colon = text.indexOf(':');
            int split = eq >= 0 ? eq : colon;
            if (text.isEmpty()) {
                throw new InvalidArgumentException("Empty flow match/action entry.", "Use the 'TYPE=value' syntax, e.g. 'IN_PORT=1'.");
            }
            if (split < 0) {
                return new Spec(text.toUpperCase(Locale.ROOT), null);
            }
            return new Spec(text.substring(0, split).trim().toUpperCase(Locale.ROOT), text.substring(split + 1).trim());
        }

        String required() {
            if (value == null || value.isEmpty()) {
                throw new InvalidArgumentException(type + " needs a value.", "Use '" + type + "=<value>'.");
            }
            return value;
        }

        long number(long min, long max) {
            String v = required();
            try {
                long n = Long.decode(v);
                if (n >= min && n <= max) {
                    return n;
                }
            }
            catch (NumberFormatException ignored) {
                // reported below
            }
            throw new InvalidArgumentException("Invalid value for " + type + ": '" + v + "'.",
                    "Expected a number between " + min + " and " + max + ".");
        }

        String mac() {
            String v = required();
            if (!MAC.matcher(v).matches()) {
                throw new InvalidArgumentException("Invalid MAC for " + type + ": '" + v + "'.", "Expected e.g. '00:00:00:00:00:01'.");
            }
            return v.toUpperCase(Locale.ROOT);
        }
    }

    public static List<Map<String, Object>> criteria(List<String> specs) {
        if (specs == null || specs.isEmpty()) {
            throw new InvalidArgumentException("A flow needs at least one match criterion.",
                    "A match-all flow would capture every packet of the device. Supported: " + SUPPORTED_CRITERIA);
        }
        Map<String, Map<String, Object>> byType = new LinkedHashMap<>();
        for (String raw : specs) {
            Spec spec = Spec.parse(raw);
            Map<String, Object> criterion = criterion(spec);
            if (byType.putIfAbsent(spec.type(), criterion) != null) {
                throw new InvalidArgumentException("Criterion " + spec.type() + " is given twice.", "Keep a single value per criterion type.");
            }
        }
        addPrerequisites(byType);
        return List.copyOf(byType.values());
    }

    public static List<Map<String, Object>> instructions(List<String> specs) {
        if (specs == null || specs.isEmpty()) {
            throw new InvalidArgumentException("A flow needs at least one action.",
                    "Use 'DROP' to drop matching packets. Supported: " + SUPPORTED_INSTRUCTIONS);
        }
        List<Map<String, Object>> instructions = new ArrayList<>();
        for (String raw : specs) {
            instructions.add(instruction(Spec.parse(raw)));
        }
        boolean drop = instructions.stream().anyMatch(i -> "NOACTION".equals(i.get("type")));
        if (drop && instructions.size() > 1) {
            throw new InvalidArgumentException("DROP cannot be combined with other actions.", "Use either DROP alone or forwarding actions.");
        }
        return List.copyOf(instructions);
    }

    private static Map<String, Object> criterion(Spec spec) {
        return switch (spec.type()) {
            case "IN_PORT" -> entry(spec.type(), "port", spec.number(0, 0xFFFFFFFFL));
            case "ETH_TYPE" -> entry(spec.type(), "ethType", ethType(spec));
            case "ETH_SRC", "ETH_DST" -> entry(spec.type(), "mac", spec.mac());
            case "VLAN_VID" -> entry(spec.type(), "vlanId", spec.number(0, 4095));
            case "VLAN_PCP" -> entry(spec.type(), "priority", spec.number(0, 7));
            case "IP_PROTO" -> entry(spec.type(), "protocol", ipProto(spec));
            case "IPV4_SRC", "IPV4_DST" -> entry(spec.type(), "ip", prefix(spec, "/32", IPV4_PREFIX));
            case "IPV6_SRC", "IPV6_DST" -> entry(spec.type(), "ip", prefix(spec, "/128", IPV6_PREFIX));
            case "TCP_SRC", "TCP_DST" -> entry(spec.type(), "tcpPort", spec.number(0, 65535));
            case "UDP_SRC", "UDP_DST" -> entry(spec.type(), "udpPort", spec.number(0, 65535));
            case "IP_DSCP" -> entry(spec.type(), "ipDscp", spec.number(0, 63));
            case "ICMPV4_TYPE" -> entry(spec.type(), "icmpType", spec.number(0, 255));
            case "ICMPV4_CODE" -> entry(spec.type(), "icmpCode", spec.number(0, 255));
            default -> throw new InvalidArgumentException("Unsupported match criterion: " + spec.type() + ".",
                    "Supported: " + SUPPORTED_CRITERIA);
        };
    }

    private static Map<String, Object> instruction(Spec spec) {
        return switch (spec.type()) {
            case "OUTPUT" -> entry("OUTPUT", "port", outputPort(spec));
            case "DROP", "NOACTION" -> entry("NOACTION", null, null);
            case "TABLE" -> entry("TABLE", "tableId", spec.number(0, 255));
            case "SET_VLAN" -> l2("VLAN_ID", "vlanId", spec.number(0, 4095));
            case "POP_VLAN" -> l2("VLAN_POP", null, null);
            case "SET_ETH_SRC" -> l2("ETH_SRC", "mac", spec.mac());
            case "SET_ETH_DST" -> l2("ETH_DST", "mac", spec.mac());
            default -> throw new InvalidArgumentException("Unsupported action: " + spec.type() + ".",
                    "Supported: " + SUPPORTED_INSTRUCTIONS);
        };
    }

    // OpenFlow rejects L3/L4 matches without their prerequisites (ETH_TYPE, IP_PROTO):
    // add them instead of letting the switch refuse the flow.
    private static void addPrerequisites(Map<String, Map<String, Object>> byType) {
        boolean ipv6 = byType.keySet().stream().anyMatch(t -> t.startsWith("IPV6_"));
        boolean l3 = ipv6 || byType.keySet().stream().anyMatch(t -> t.startsWith("IPV4_") || t.startsWith("TCP_")
                || t.startsWith("UDP_") || t.startsWith("ICMPV4_") || t.equals("IP_PROTO") || t.equals("IP_DSCP"));
        if (!byType.containsKey("IP_PROTO")) {
            Integer proto = byType.keySet().stream().anyMatch(t -> t.startsWith("TCP_")) ? Integer.valueOf(6)
                    : byType.keySet().stream().anyMatch(t -> t.startsWith("UDP_")) ? Integer.valueOf(17)
                    : byType.keySet().stream().anyMatch(t -> t.startsWith("ICMPV4_")) ? Integer.valueOf(1) : null;
            if (proto != null) {
                byType.put("IP_PROTO", entry("IP_PROTO", "protocol", proto));
            }
        }
        if (l3 && !byType.containsKey("ETH_TYPE")) {
            Map<String, Map<String, Object>> reordered = new LinkedHashMap<>();
            reordered.put("ETH_TYPE", entry("ETH_TYPE", "ethType", ipv6 ? "0x86dd" : "0x0800"));
            reordered.putAll(byType);
            byType.clear();
            byType.putAll(reordered);
        }
    }

    private static String ethType(Spec spec) {
        String v = spec.required().toUpperCase(Locale.ROOT);
        if (ETH_TYPES.containsKey(v)) {
            return ETH_TYPES.get(v);
        }
        return "0x%04x".formatted(spec.number(0, 0xFFFF));
    }

    private static long ipProto(Spec spec) {
        Integer alias = IP_PROTOS.get(spec.required().toUpperCase(Locale.ROOT));
        return alias != null ? alias : spec.number(0, 255);
    }

    private static String prefix(Spec spec, String defaultMask, Pattern pattern) {
        String v = spec.required();
        String withMask = v.contains("/") ? v : v + defaultMask;
        if (!pattern.matcher(withMask).matches()) {
            throw new InvalidArgumentException("Invalid IP prefix for " + spec.type() + ": '" + v + "'.",
                    "Expected an address or prefix, e.g. '10.0.0.1' or '10.0.0.0/24'.");
        }
        return withMask;
    }

    private static Object outputPort(Spec spec) {
        String v = spec.required().toUpperCase(Locale.ROOT);
        if (LOGICAL_PORTS.contains(v)) {
            return v;
        }
        return spec.number(0, 0xFFFFFFFFL);
    }

    private static Map<String, Object> entry(String type, String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type);
        if (key != null) {
            map.put(key, value);
        }
        return map;
    }

    private static Map<String, Object> l2(String subtype, String key, Object value) {
        Map<String, Object> map = entry("L2MODIFICATION", null, null);
        map.put("subtype", subtype);
        if (key != null) {
            map.put(key, value);
        }
        return map;
    }
}
