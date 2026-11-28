package com.ortegakb.onos_mcp_server.application;

import java.util.Locale;

import com.ortegakb.onos_mcp_server.support.OnosIds;
import com.ortegakb.onos_mcp_server.support.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApplicationTools {

    private final ApplicationService applications;

    @McpTool(name = "list-applications", title = "List ONOS applications",
            description = """
                    List applications installed on the ONOS controller (name, version, state, category). \
                    Filter with state=ACTIVE to see what is running; most installed apps are INSTALLED (inactive).""",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Page<ApplicationSummary> listApplications(
            @McpToolParam(required = false, description = "Only applications in this state") ApplicationState state,
            @McpToolParam(required = false, description = "Case-insensitive substring of the name, e.g. 'fwd'") String nameContains,
            @McpToolParam(required = false, description = "Index of the first item (default 0)") Integer offset,
            @McpToolParam(required = false, description = "Maximum items to return (default 100, max 500)") Integer limit) {
        String needle = nameContains == null || nameContains.isBlank() ? null : nameContains.toLowerCase(Locale.ROOT);
        var matching = applications.listAll().stream()
                .filter(app -> state == null || state.name().equals(app.state()))
                .filter(app -> needle == null || (app.name() != null && app.name().toLowerCase(Locale.ROOT).contains(needle)))
                .map(ApplicationSummary::from)
                .toList();
        return Page.of(matching, offset, limit, 100, 500);
    }

    @McpTool(name = "get-application", title = "Get an ONOS application",
            description = "Details of one ONOS application: description, origin, required applications, features and permissions.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public ApplicationDetail getApplication(
            @McpToolParam(description = "Application name, e.g. 'org.onosproject.fwd'") String name,
            @McpToolParam(required = false, description = "Also return the (long) readme text (default false)") Boolean includeReadme) {
        return ApplicationDetail.from(applications.get(OnosIds.appName(name)), Boolean.TRUE.equals(includeReadme));
    }
}
