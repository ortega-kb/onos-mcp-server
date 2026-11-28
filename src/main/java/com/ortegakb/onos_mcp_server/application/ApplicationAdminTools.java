package com.ortegakb.onos_mcp_server.application;

import com.ortegakb.onos_mcp_server.support.OnosIds;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "onos.mcp", name = "read-only", havingValue = "false", matchIfMissing = true)
public class ApplicationAdminTools {

    private final ApplicationService applications;

    @McpTool(name = "activate-application", title = "Activate an ONOS application",
            description = "Activate an installed ONOS application (and its required applications). Returns the application state afterwards.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public ApplicationSummary activateApplication(
            @McpToolParam(description = "Application name, e.g. 'org.onosproject.fwd'") String name) {
        return ApplicationSummary.from(applications.activate(OnosIds.appName(name)));
    }

    @McpTool(name = "deactivate-application", title = "Deactivate an ONOS application",
            description = """
                    Deactivate an ONOS application. This can remove the flows and intents it installed and disrupt traffic \
                    (e.g. org.onosproject.fwd). Returns the application state afterwards.""",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = true, openWorldHint = false))
    public ApplicationSummary deactivateApplication(
            @McpToolParam(description = "Application name, e.g. 'org.onosproject.fwd'") String name) {
        return ApplicationSummary.from(applications.deactivate(OnosIds.appName(name)));
    }
}
