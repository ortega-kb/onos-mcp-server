package com.ortegakb.onos_mcp_server.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration(proxyBeanMethods = false)
public class McpAccessConfig {

    @Bean
    FilterRegistrationBean<McpAccessFilter> mcpAccessFilter(
            McpAccessProperties properties,
            @Value("${spring.ai.mcp.server.streamable-http.mcp-endpoint:/mcp}") String mcpEndpoint,
            @Value("${server.address:}") String serverAddress) {
        FilterRegistrationBean<McpAccessFilter> registration =
                new FilterRegistrationBean<>(new McpAccessFilter(properties, serverAddress));
        registration.addUrlPatterns(mcpEndpoint, mcpEndpoint + "/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
