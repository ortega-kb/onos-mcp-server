package com.ortegakb.onos_mcp_server.config;

import org.springframework.cloud.openfeign.clientconfig.HttpClient5FeignConfiguration.HttpClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OnosHttpClientConfig {

    @Bean
    HttpClientBuilderCustomizer disableHttpClientRetries() {
        return builder -> builder.disableAutomaticRetries();
    }
}
