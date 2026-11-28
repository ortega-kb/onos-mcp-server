package com.ortegakb.onos_mcp_server.support;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validates identifiers coming from the model before they are put in an ONOS URL.
 * Fails fast with a hint instead of letting ONOS answer with an opaque 400/404.
 */
public final class OnosIds {

    private static final Pattern DEVICE_ID = Pattern.compile("^[a-z][a-z0-9+.-]*:[^\\s/?#]{1,200}$");
    private static final Pattern MAC = Pattern.compile("^(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$");
    private static final Pattern VLAN = Pattern.compile("^(?:None|-?\\d{1,4})$");
    private static final Pattern APP_NAME = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{0,200}$");
    private static final Pattern FLOW_ID = Pattern.compile("^(?:\\d{1,20}|-\\d{1,19}|0x[0-9A-Fa-f]{1,16})$");

    private OnosIds() {
    }

    public record HostKey(String mac, String vlan) {
        public String id() {
            return mac + "/" + vlan;
        }
    }

    public static String deviceId(String value) {
        String id = trim(value);
        if (id == null || !DEVICE_ID.matcher(id).matches()) {
            throw new InvalidArgumentException("Invalid device ID: '" + value + "'.",
                    "Expected '<scheme>:<id>', e.g. 'of:0000000000000001'. Call list-devices to get valid IDs.");
        }
        return id;
    }

    public static boolean isDeviceId(String value) {
        String id = trim(value);
        return id != null && DEVICE_ID.matcher(id).matches() && !MAC.matcher(id).matches() && !id.contains("/");
    }

    /** Accepts {@code MAC/VLAN} (ONOS host ID) or a bare MAC (untagged host, VLAN None). */
    public static HostKey hostId(String value) {
        String id = trim(value);
        if (id != null) {
            int slash = id.indexOf('/');
            String mac = slash < 0 ? id : id.substring(0, slash);
            String vlan = slash < 0 ? "None" : id.substring(slash + 1);
            if (MAC.matcher(mac).matches() && VLAN.matcher(vlan).matches()) {
                return new HostKey(mac.toUpperCase(Locale.ROOT), vlan);
            }
        }
        throw new InvalidArgumentException("Invalid host ID: '" + value + "'.",
                "Expected 'MAC/VLAN' (e.g. '00:00:00:00:00:01/None') or a bare MAC. Call list-hosts to get valid IDs.");
    }

    public static String appName(String value) {
        String name = trim(value);
        if (name == null || !APP_NAME.matcher(name).matches()) {
            throw new InvalidArgumentException("Invalid application name: '" + value + "'.",
                    "Expected a name like 'org.onosproject.fwd'. Call list-applications to get valid names.");
        }
        return name;
    }

    public static String flowId(String value) {
        String id = trim(value);
        if (id == null || !FLOW_ID.matcher(id).matches()) {
            throw new InvalidArgumentException("Invalid flow ID: '" + value + "'.",
                    "Use the 'id' field returned by list-flows or add-flow.");
        }
        return id;
    }

    private static String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
