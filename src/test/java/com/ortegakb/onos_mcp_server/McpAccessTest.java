package com.ortegakb.onos_mcp_server;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { "onos.mcp.api-key=s3cret", "onos.mcp.read-only=true" })
class McpAccessTest extends OnosStub {

    private static final String INITIALIZE = """
            {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
             "capabilities":{},"clientInfo":{"name":"test","version":"1"}}}""";

    @LocalServerPort
    int port;

    @Test
    void rejectsRequestsWithoutTheApiKey() throws Exception {
        assertThat(post(null, null).statusCode()).isEqualTo(401);
        assertThat(post("Bearer wrong", null).statusCode()).isEqualTo(401);
    }

    @Test
    void rejectsForeignBrowserOrigins() throws Exception {
        assertThat(post("Bearer s3cret", "https://evil.example").statusCode()).isEqualTo(403);
        assertThat(post("Bearer s3cret", "http://localhost:6274").statusCode()).isEqualTo(200);
    }

    @Test
    void readOnlyModeHidesWriteTools() {
        var transport = HttpClientStreamableHttpTransport.builder("http://127.0.0.1:" + port)
                .endpoint("/mcp")
                .requestBuilder(HttpRequest.newBuilder().header("X-API-Key", "s3cret"))
                .build();
        try (var client = McpClient.sync(transport).build()) {
            client.initialize();
            assertThat(client.listTools().tools()).extracting(McpSchema.Tool::name)
                    .contains("list-flows", "network-summary")
                    .doesNotContain("add-flow", "delete-flow", "activate-application", "deactivate-application");
        }
    }

    private HttpResponse<String> post(String authorization, String origin) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(INITIALIZE));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        if (origin != null) {
            request.header("Origin", origin);
        }
        try (HttpClient http = HttpClient.newHttpClient()) {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
