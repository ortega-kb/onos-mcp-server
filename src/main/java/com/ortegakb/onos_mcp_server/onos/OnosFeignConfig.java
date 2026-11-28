package com.ortegakb.onos_mcp_server.onos;

import java.time.Duration;

import com.ortegakb.onos_mcp_server.config.OnosProperties;
import feign.Client;
import feign.auth.BasicAuthRequestInterceptor;
import feign.codec.ErrorDecoder;
import feign.hc5.ApacheHttp5Client;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.springframework.context.annotation.Bean;

/**
 * Configuration shared by the ONOS Feign clients, referenced through
 * {@code @FeignClient(configuration = ...)}. Deliberately not annotated with
 * {@code @Configuration}: component scanning would otherwise register these beans for
 * every Feign client of the application.
 */
public class OnosFeignConfig {

    @Bean
    BasicAuthRequestInterceptor onosBasicAuth(OnosProperties properties) {
        return new BasicAuthRequestInterceptor(properties.username(), properties.password());
    }

    @Bean
    ErrorDecoder onosErrorDecoder() {
        return new OnosErrorDecoder();
    }

    /** Pooled HttpClient 5 (created by Spring Cloud OpenFeign) wrapped with GET retries. */
    @Bean
    Client onosHttpClient(CloseableHttpClient httpClient5) {
        return new RetryingClient(new ApacheHttp5Client(httpClient5), 3, Duration.ofMillis(200));
    }
}
