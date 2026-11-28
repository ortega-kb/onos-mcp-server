package com.ortegakb.onos_mcp_server.application;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosApplication;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApplicationSummary(String name, String version, String state, String category, String origin) {

    public static ApplicationSummary from(OnosApplication app) {
        return new ApplicationSummary(app.name(), app.version(), app.state(), app.category(), app.origin());
    }
}
