package com.ortegakb.onos_mcp_server.host;

import java.util.Comparator;
import java.util.List;

import com.ortegakb.onos_mcp_server.config.CacheConfig;
import com.ortegakb.onos_mcp_server.onos.OnosException;
import com.ortegakb.onos_mcp_server.onos.client.OnosHostClient;
import com.ortegakb.onos_mcp_server.onos.dto.OnosHost;
import com.ortegakb.onos_mcp_server.support.OnosIds.HostKey;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HostService {

    private final OnosHostClient client;

    @Cacheable(CacheConfig.HOSTS)
    public List<OnosHost> listAll() {
        OnosHost.Listing listing = client.list();
        if (listing == null || listing.hosts() == null) {
            return List.of();
        }
        return listing.hosts().stream()
                .sorted(Comparator.comparing(OnosHost::id, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public OnosHost get(HostKey key) {
        try {
            return client.get(key.mac(), key.vlan());
        }
        catch (OnosException.NotFound e) {
            throw new OnosException.NotFound("Host '" + key.id() + "' not found in ONOS.",
                    "Call list-hosts to get valid host IDs. Hosts appear once they have sent traffic.");
        }
    }
}
