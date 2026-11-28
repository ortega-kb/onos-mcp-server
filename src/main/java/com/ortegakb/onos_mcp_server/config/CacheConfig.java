package com.ortegakb.onos_mcp_server.config;

import java.time.Duration;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfig {

    public static final String APPLICATIONS = "onos.applications";
    public static final String DEVICES = "onos.devices";
    public static final String HOSTS = "onos.hosts";
    public static final String LINKS = "onos.links";

    @Bean
    CacheManager cacheManager(OnosCacheProperties properties) {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setAllowNullValues(false);
        register(manager, APPLICATIONS, properties.applicationsTtl());
        register(manager, DEVICES, properties.inventoryTtl());
        register(manager, HOSTS, properties.inventoryTtl());
        register(manager, LINKS, properties.inventoryTtl());
        return manager;
    }

    private static void register(CaffeineCacheManager manager, String name, Duration ttl) {
        manager.registerCustomCache(name, Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(16)
                .build());
    }
}
