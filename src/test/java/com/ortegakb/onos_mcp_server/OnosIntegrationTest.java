package com.ortegakb.onos_mcp_server;

import java.util.List;

import com.github.tomakehurst.wiremock.http.Fault;
import com.ortegakb.onos_mcp_server.application.ApplicationAdminTools;
import com.ortegakb.onos_mcp_server.application.ApplicationService;
import com.ortegakb.onos_mcp_server.application.ApplicationState;
import com.ortegakb.onos_mcp_server.application.ApplicationTools;
import com.ortegakb.onos_mcp_server.device.DeviceTools;
import com.ortegakb.onos_mcp_server.flow.FlowAdminTools;
import com.ortegakb.onos_mcp_server.flow.FlowState;
import com.ortegakb.onos_mcp_server.flow.FlowTools;
import com.ortegakb.onos_mcp_server.host.HostTools;
import com.ortegakb.onos_mcp_server.onos.OnosException;
import com.ortegakb.onos_mcp_server.topology.TopologyTools;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class OnosIntegrationTest extends OnosStub {

    @Autowired DeviceTools deviceTools;
    @Autowired HostTools hostTools;
    @Autowired FlowTools flowTools;
    @Autowired FlowAdminTools flowAdminTools;
    @Autowired ApplicationTools applicationTools;
    @Autowired ApplicationAdminTools applicationAdminTools;
    @Autowired ApplicationService applicationService;
    @Autowired TopologyTools topologyTools;

    @Test
    void sendsBasicAuthAndReturnsCompactDevices() {
        var page = deviceTools.listDevices(null, null, null);

        assertThat(page.total()).isEqualTo(2);
        assertThat(page.items().getFirst().name()).isEqualTo("s1");
        assertThat(page.items().getFirst().managementAddress()).isEqualTo("172.17.0.1");
        ONOS.verify(getRequestedFor(urlEqualTo(onos("/onos/v1/devices")))
                .withHeader("Authorization", equalTo("Basic b25vczpyb2Nrcw==")));
    }

    @Test
    void getDeviceAggregatesDevicePortsAndFlowsInParallel() {
        var detail = deviceTools.getDevice("of:0000000000000001");

        assertThat(detail.ports()).extracting("name").containsExactly("s1", "s1-eth1");
        assertThat(detail.flows().total()).isEqualTo(3);
        assertThat(detail.annotations()).containsEntry("protocol", "OF_14");
    }

    @Test
    void notFoundBecomesAnActionableMessage() {
        String body = "{\"code\":404,\"message\":\"Device is not found\"}";
        for (String url : List.of("/onos/v1/devices/of:0000000000000009", "/onos/v1/devices/of:0000000000000009/ports",
                "/onos/v1/flows/of:0000000000000009")) {
            ONOS.stubFor(get(urlEqualTo(onos(url))).willReturn(aResponse().withStatus(404).withBody(body)));
        }

        assertThatThrownBy(() -> deviceTools.getDevice("of:0000000000000009"))
                .isInstanceOf(OnosException.NotFound.class)
                .hasMessage("Device 'of:0000000000000009' not found in ONOS.")
                .hasRootCauseMessage("Call list-devices to get valid device IDs.");
    }

    @Test
    void badCredentialsAreReportedAsSuch() {
        ONOS.stubFor(get(urlEqualTo(onos("/onos/v1/hosts"))).willReturn(aResponse().withStatus(401)));

        assertThatThrownBy(() -> hostTools.listHosts(null, null, null, null, null))
                .isInstanceOf(OnosException.Unauthorized.class)
                .hasRootCauseMessage("Check ONOS_CONTROLLER_USERNAME / ONOS_CONTROLLER_PASSWORD on the MCP server.");
    }

    @Test
    void unreachableOnosIsRetriedForGetsThenReported() {
        ONOS.stubFor(get(urlEqualTo(onos("/onos/v1/hosts"))).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        assertThatThrownBy(() -> hostTools.listHosts(null, null, null, null, null))
                .isInstanceOf(OnosException.Unavailable.class)
                .hasMessage("ONOS is unreachable (GET /onos/v1/hosts).");
        ONOS.verify(3, getRequestedFor(urlEqualTo(onos("/onos/v1/hosts"))));
    }

    @Test
    void writesAreNeverRetried() {
        ONOS.stubFor(post(urlPathEqualTo(onos("/onos/v1/flows/of:0000000000000001")))
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        assertThatThrownBy(() -> flowAdminTools.addFlow("of:0000000000000001", List.of("IN_PORT=1"), List.of("OUTPUT=2"),
                null, null, null, null)).isInstanceOf(OnosException.Unavailable.class);
        ONOS.verify(1, postRequestedFor(urlPathEqualTo(onos("/onos/v1/flows/of:0000000000000001"))));
    }

    @Test
    void addFlowSendsOnosJsonAndReturnsTheNewFlowId() {
        ONOS.stubFor(post(urlPathEqualTo(onos("/onos/v1/flows/of:0000000000000001"))).willReturn(aResponse()
                .withStatus(201)
                .withHeader("Location", ONOS.baseUrl() + "/onos/v1/flows/of:0000000000000001/54043196552910465")));

        var created = flowAdminTools.addFlow("of:0000000000000001", List.of("IPV4_DST=10.0.0.2"), List.of("OUTPUT=2"),
                null, null, null, "org.onosproject.cli");

        assertThat(created.flowId()).isEqualTo("54043196552910465");
        assertThat(created.selector()).isEqualTo("ETH_TYPE=0x0800, IPV4_DST=10.0.0.2/32");
        ONOS.verify(postRequestedFor(urlEqualTo(onos("/onos/v1/flows/of:0000000000000001?appId=org.onosproject.cli")))
                .withRequestBody(equalToJson("""
                        {"priority":40000,"timeout":0,"isPermanent":true,"deviceId":"of:0000000000000001",
                         "treatment":{"instructions":[{"type":"OUTPUT","port":2}]},
                         "selector":{"criteria":[{"type":"ETH_TYPE","ethType":"0x0800"},{"type":"IPV4_DST","ip":"10.0.0.2/32"}]}}""")));
    }

    @Test
    void deleteFlowCallsTheFlowEndpoint() {
        ONOS.stubFor(delete(urlEqualTo(onos("/onos/v1/flows/of:0000000000000001/123"))).willReturn(aResponse().withStatus(204)));

        assertThat(flowAdminTools.deleteFlow("of:0000000000000001", "123").flowId()).isEqualTo("123");
        ONOS.verify(deleteRequestedFor(urlEqualTo(onos("/onos/v1/flows/of:0000000000000001/123"))));
    }

    @Test
    void listFlowsFiltersFormatsAndPages() {
        var pending = flowTools.listFlows(null, null, FlowState.PENDING_ADD, null, null);

        assertThat(pending.total()).isEqualTo(1);
        assertThat(pending.items().getFirst().selector()).isEqualTo("ETH_TYPE=0x800, IPV4_DST=10.0.0.9/32");
        assertThat(pending.items().getFirst().treatment()).isEqualTo("DROP");

        var firstPage = flowTools.listFlows("of:0000000000000001", "org.onosproject.fwd", null, 0, 1);
        assertThat(firstPage.total()).isEqualTo(1);
        assertThat(firstPage.items().getFirst().treatment()).isEqualTo("OUTPUT=2");
        ONOS.verify(getRequestedFor(urlEqualTo(onos("/onos/v1/flows/of:0000000000000001"))));
    }

    @Test
    void applicationListIsCachedAndEvictedAfterAChange() {
        ONOS.stubFor(delete(urlEqualTo(onos("/onos/v1/applications/org.onosproject.fwd/active"))).willReturn(aResponse().withStatus(204)));
        stubJson("/onos/v1/applications/org.onosproject.fwd", "fwd-installed.json");

        assertThat(applicationTools.listApplications(ApplicationState.ACTIVE, null, null, null).total()).isEqualTo(2);
        applicationService.listAll();
        ONOS.verify(1, getRequestedFor(urlEqualTo(onos("/onos/v1/applications"))));

        var after = applicationAdminTools.deactivateApplication("org.onosproject.fwd");
        assertThat(after.state()).isEqualTo("INSTALLED");

        applicationService.listAll();
        ONOS.verify(2, getRequestedFor(urlEqualTo(onos("/onos/v1/applications"))));
    }

    @Test
    void getApplicationOmitsTheReadmeByDefault() {
        stubJson("/onos/v1/applications/org.onosproject.fwd", "fwd-installed.json");

        assertThat(applicationTools.getApplication("org.onosproject.fwd", null).readme()).isNull();
        assertThat(applicationTools.getApplication("org.onosproject.fwd", true).readme()).isEqualTo("Long readme text");
    }

    @Test
    void networkSummaryCombinesEveryInventory() {
        var summary = topologyTools.networkSummary();

        assertThat(summary.devices().total()).isEqualTo(2);
        assertThat(summary.devices().unavailable()).containsExactly("of:0000000000000002");
        assertThat(summary.hosts()).isEqualTo(2);
        assertThat(summary.links().byState()).containsEntry("ACTIVE", 2L);
        assertThat(summary.clusters()).isEqualTo(1);
        assertThat(summary.flows().byState()).containsEntry("ADDED", 2L).containsEntry("PENDING_ADD", 1L);
        assertThat(summary.activeApplications()).containsExactly("org.onosproject.fwd", "org.onosproject.openflow");
    }

    @Test
    void findPathsResolvesHostsToTheirEdgeDevice() {
        stubJson("/onos/v1/hosts/00:00:00:00:00:02/None", "host-1.json");
        ONOS.stubFor(get(urlEqualTo(onos("/onos/v1/hosts/00:00:00:00:00:02/None"))).willReturn(aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody(fixture("host-1.json").replace("00:00:00:00:00:01", "00:00:00:00:00:02")
                        .replace("of:0000000000000001", "of:0000000000000002"))));

        var result = topologyTools.findPaths("00:00:00:00:00:01", "00:00:00:00:00:02/None");

        assertThat(result.src().attachment()).isEqualTo("of:0000000000000001/1");
        assertThat(result.paths()).singleElement().satisfies(p ->
                assertThat(p.links()).containsExactly("of:0000000000000001/2 -> of:0000000000000002/2"));
    }

    @Test
    void portStatisticsCanBeLimitedToProblems() {
        var problems = topologyTools.getPortStatistics(null, true, null, null);

        assertThat(problems.items()).singleElement().satisfies(s -> {
            assertThat(s.port()).isEqualTo("2");
            assertThat(s.rxDropped()).isEqualTo(3);
        });
    }
}
