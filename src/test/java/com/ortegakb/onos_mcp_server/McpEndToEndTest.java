package com.ortegakb.onos_mcp_server;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpEndToEndTest extends OnosStub {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connect() {
        client = McpClient.sync(HttpClientStreamableHttpTransport.builder("http://127.0.0.1:" + port)
                .endpoint("/mcp")
                .build()).build();
        client.initialize();
    }

    @AfterEach
    void disconnect() {
        client.closeGracefully();
    }

    @Test
    @SuppressWarnings("unchecked")
    void exposesEveryToolWithBehaviourHints() {
        var tools = client.listTools().tools();

        assertThat(tools).extracting(McpSchema.Tool::name).containsExactlyInAnyOrder(
                "list-applications", "get-application", "activate-application", "deactivate-application",
                "list-devices", "get-device", "list-hosts", "get-host",
                "list-flows", "add-flow", "delete-flow",
                "network-summary", "list-links", "find-paths", "get-port-statistics", "list-intents");
        assertThat(tool(tools, "list-flows").annotations().readOnlyHint()).isTrue();
        assertThat(tool(tools, "list-flows").annotations().destructiveHint()).isFalse();
        assertThat(tool(tools, "delete-flow").annotations().destructiveHint()).isTrue();
        assertThat((List<Object>) tool(tools, "list-flows").inputSchema().get("required")).isNullOrEmpty();
        assertThat((List<Object>) tool(tools, "add-flow").inputSchema().get("required"))
                .containsExactlyInAnyOrder("deviceId", "match", "actions");
    }

    @Test
    void callsToolsAndReturnsCompactJson() {
        var result = client.callTool(new McpSchema.CallToolRequest("list-devices", Map.of("available", false)));

        assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
        String text = text(result);
        assertThat(text).contains("\"total\":1", "of:0000000000000002").doesNotContain("of:0000000000000001");
        assertThat(text).doesNotContain("null");
    }

    @Test
    void reportsInvalidArgumentsAsToolErrorsWithAHint() {
        var result = client.callTool(new McpSchema.CallToolRequest("get-device", Map.of("id", "switch-1")));

        assertThat(result.isError()).isTrue();
        assertThat(text(result)).contains("Invalid device ID: 'switch-1'.", "Call list-devices to get valid IDs.");
    }

    @Test
    void servesResourcesAndTemplates() {
        assertThat(client.listResources().resources()).extracting(McpSchema.Resource::uri)
                .contains("onos://topology", "onos://devices", "onos://applications/active");
        assertThat(client.listResourceTemplates().resourceTemplates()).extracting(McpSchema.ResourceTemplate::uriTemplate)
                .contains("onos://devices/{deviceId}");

        var devices = client.readResource(new McpSchema.ReadResourceRequest("onos://devices"));
        assertThat(((McpSchema.TextResourceContents) devices.contents().getFirst()).text()).contains("\"name\":\"s1\"");

        var device = client.readResource(new McpSchema.ReadResourceRequest("onos://devices/of:0000000000000001"));
        assertThat(((McpSchema.TextResourceContents) device.contents().getFirst()).text()).contains("s1-eth1");
    }

    @Test
    void servesPromptsWithArgumentCompletion() {
        assertThat(client.listPrompts().prompts()).extracting(McpSchema.Prompt::name)
                .containsExactlyInAnyOrder("diagnose-host-connectivity", "audit-device-flows");

        var prompt = client.getPrompt(new McpSchema.GetPromptRequest("audit-device-flows",
                Map.of("deviceId", "of:0000000000000001")));
        var message = (McpSchema.TextContent) prompt.messages().getFirst().content();
        assertThat(message.text()).contains("list-flows deviceId=of:0000000000000001");

        var completion = client.completeCompletion(new McpSchema.CompleteRequest(
                new McpSchema.PromptReference("audit-device-flows"),
                new McpSchema.CompleteRequest.CompleteArgument("deviceId", "0002")));
        assertThat(completion.completion().values()).containsExactly("of:0000000000000002");
    }

    private static McpSchema.Tool tool(List<McpSchema.Tool> tools, String name) {
        return tools.stream().filter(t -> t.name().equals(name)).findFirst().orElseThrow();
    }

    private static String text(McpSchema.CallToolResult result) {
        return ((McpSchema.TextContent) result.content().getFirst()).text();
    }
}
