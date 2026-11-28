package com.ortegakb.onos_mcp_server.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Connection settings for the ONOS REST API.
 *
 * @param host     base URL of the controller, e.g. {@code http://localhost:8181}
 * @param username ONOS user allowed to call the REST API
 * @param password password of that user
 */
@Validated
@ConfigurationProperties(prefix = "onos.controller")
public record OnosProperties(
        @NotBlank String host,
        @NotBlank String username,
        @NotBlank String password) {
}
