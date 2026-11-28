package com.ortegakb.onos_mcp_server.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Time-to-live of the short-lived caches placed in front of ONOS.
 *
 * @param applicationsTtl TTL of the application list (changes rarely)
 * @param inventoryTtl    TTL of devices, hosts and links
 */
@ConfigurationProperties(prefix = "onos.cache")
public record OnosCacheProperties(
        @DefaultValue("30s") Duration applicationsTtl,
        @DefaultValue("10s") Duration inventoryTtl) {
}
