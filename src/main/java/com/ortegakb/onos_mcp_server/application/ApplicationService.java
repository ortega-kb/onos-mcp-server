package com.ortegakb.onos_mcp_server.application;

import java.util.Comparator;
import java.util.List;

import com.ortegakb.onos_mcp_server.config.CacheConfig;
import com.ortegakb.onos_mcp_server.onos.OnosException;
import com.ortegakb.onos_mcp_server.onos.client.OnosApplicationClient;
import com.ortegakb.onos_mcp_server.onos.dto.OnosApplication;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final OnosApplicationClient client;

    @Cacheable(CacheConfig.APPLICATIONS)
    public List<OnosApplication> listAll() {
        OnosApplication.Listing listing = client.list();
        if (listing == null || listing.applications() == null) {
            return List.of();
        }
        return listing.applications().stream()
                .sorted(Comparator.comparing(OnosApplication::name, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public OnosApplication get(String name) {
        try {
            return client.get(name);
        }
        catch (OnosException.NotFound e) {
            throw notFound(name);
        }
    }

    @CacheEvict(cacheNames = CacheConfig.APPLICATIONS, allEntries = true)
    public OnosApplication activate(String name) {
        try {
            client.activate(name);
        }
        catch (OnosException.NotFound e) {
            throw notFound(name);
        }
        return get(name);
    }

    @CacheEvict(cacheNames = CacheConfig.APPLICATIONS, allEntries = true)
    public OnosApplication deactivate(String name) {
        try {
            client.deactivate(name);
        }
        catch (OnosException.NotFound e) {
            throw notFound(name);
        }
        return get(name);
    }

    private static OnosException.NotFound notFound(String name) {
        return new OnosException.NotFound("Application '" + name + "' is not installed on ONOS.",
                "Call list-applications to get valid application names.");
    }
}
