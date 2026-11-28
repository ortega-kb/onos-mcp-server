package com.ortegakb.onos_mcp_server.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Access control for the MCP endpoint.
 *
 * @param readOnly       when true, tools that change the network (activate/deactivate
 *                       applications, add/delete flows) are not registered at all
 * @param apiKey         when set, every MCP request must carry
 *                       {@code Authorization: Bearer <key>} or {@code X-API-Key: <key>}
 * @param allowedOrigins browser origins allowed to call the endpoint; when empty, only
 *                       loopback origins (localhost, 127.0.0.1, [::1]) are accepted
 */
@ConfigurationProperties(prefix = "onos.mcp")
public record McpAccessProperties(
        @DefaultValue("false") boolean readOnly,
        String apiKey,
        @DefaultValue List<String> allowedOrigins) {

    public boolean apiKeyRequired() {
        return apiKey != null && !apiKey.isBlank();
    }
}
