package com.ortegakb.onos_mcp_server.onos;

import com.ortegakb.onos_mcp_server.support.ToolException;

public class OnosException extends ToolException {

    private final int status;

    public OnosException(int status, String message, String detail) {
        super(message, detail);
        this.status = status;
    }

    public int status() {
        return status;
    }

    public static class NotFound extends OnosException {
        public NotFound(String message, String detail) {
            super(404, message, detail);
        }
    }

    public static class Unauthorized extends OnosException {
        public Unauthorized(int status, String endpoint) {
            super(status, "ONOS rejected the credentials (HTTP " + status + ") on " + endpoint + ".",
                    "Check ONOS_CONTROLLER_USERNAME / ONOS_CONTROLLER_PASSWORD on the MCP server.");
        }
    }

    public static class BadRequest extends OnosException {
        public BadRequest(int status, String endpoint, String onosMessage) {
            super(status, "ONOS rejected the request (HTTP " + status + ") on " + endpoint + ".",
                    onosMessage == null ? "Check the arguments and retry." : "ONOS says: " + onosMessage);
        }
    }

    public static class ServerError extends OnosException {
        public ServerError(int status, String endpoint, String onosMessage) {
            super(status, "ONOS failed with HTTP " + status + " on " + endpoint + ".",
                    onosMessage == null ? "The controller may be starting or overloaded; retry later." : "ONOS says: " + onosMessage);
        }
    }

    public static class Unavailable extends OnosException {
        public Unavailable(String endpoint, String cause) {
            super(0, "ONOS is unreachable (" + endpoint + ").",
                    "Cause: " + cause + ". Check that the controller is running and that ONOS_CONTROLLER_HOST is correct.");
        }
    }
}
