package com.ortegakb.onos_mcp_server;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

public abstract class OnosStub {

    protected static final WireMockServer ONOS = new WireMockServer(WireMockConfiguration.options().dynamicPort());

    static {
        ONOS.start();
    }

    @Autowired
    private CacheManager cacheManager;

    @DynamicPropertySource
    static void onosProperties(DynamicPropertyRegistry registry) {
        registry.add("onos.controller.host", ONOS::baseUrl);
    }

    @BeforeEach
    void resetOnos() {
        ONOS.resetAll();
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
        stubJson("/onos/v1/applications", "applications.json");
        stubJson("/onos/v1/devices", "devices.json");
        stubJson("/onos/v1/devices/of:0000000000000001", "device-of1.json");
        stubJson("/onos/v1/devices/of:0000000000000001/ports", "ports-of1.json");
        stubJson("/onos/v1/hosts", "hosts.json");
        stubJson("/onos/v1/hosts/00:00:00:00:00:01/None", "host-1.json");
        stubJson("/onos/v1/flows", "flows.json");
        stubJson("/onos/v1/flows/of:0000000000000001", "flows.json");
        stubJson("/onos/v1/links", "links.json");
        stubJson("/onos/v1/topology", "topology.json");
        stubJson("/onos/v1/paths/of:0000000000000001/of:0000000000000002", "paths.json");
        stubJson("/onos/v1/statistics/ports", "port-stats.json");
        stubJson("/onos/v1/intents", "intents.json");
    }

    protected static String onos(String path) {
        return path.replace(":", "%3A");
    }

    protected static void stubJson(String url, String fixture) {
        ONOS.stubFor(get(urlEqualTo(onos(url))).willReturn(aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody(fixture(fixture))));
    }

    protected static String fixture(String name) {
        try {
            return new ClassPathResource("onos/" + name).getContentAsString(StandardCharsets.UTF_8);
        }
        catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
