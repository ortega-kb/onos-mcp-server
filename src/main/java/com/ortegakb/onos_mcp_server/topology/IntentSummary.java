package com.ortegakb.onos_mcp_server.topology;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosIntent;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record IntentSummary(String id, String key, String type, String appId, String state, List<String> resources) {

    public static IntentSummary from(OnosIntent intent) {
        return new IntentSummary(intent.id(), intent.key(), intent.type(), intent.appId(), intent.state(),
                intent.resources());
    }
}
