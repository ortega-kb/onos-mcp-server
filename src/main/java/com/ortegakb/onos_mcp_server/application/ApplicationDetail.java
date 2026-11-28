package com.ortegakb.onos_mcp_server.application;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosApplication;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApplicationDetail(
        String name,
        Integer id,
        String version,
        String state,
        String category,
        String origin,
        String description,
        String url,
        List<String> requiredApps,
        List<String> features,
        List<String> permissions,
        String readme) {

    public static ApplicationDetail from(OnosApplication app, boolean includeReadme) {
        return new ApplicationDetail(app.name(), app.id(), app.version(), app.state(), app.category(),
                app.origin(), app.description(), app.url(), app.requiredApps(), app.features(),
                app.permissions(), includeReadme ? app.readme() : null);
    }
}
