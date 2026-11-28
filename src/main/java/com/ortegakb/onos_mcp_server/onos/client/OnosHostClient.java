package com.ortegakb.onos_mcp_server.onos.client;

import com.ortegakb.onos_mcp_server.onos.OnosFeignConfig;
import com.ortegakb.onos_mcp_server.onos.dto.OnosHost;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "onos-hosts", url = "${onos.controller.host}", path = "/onos/v1/hosts",
        configuration = OnosFeignConfig.class)
public interface OnosHostClient {

    @GetMapping
    OnosHost.Listing list();

    // A host ID is "MAC/VLAN": use the explicit two-segment endpoint rather than
    // relying on an unencoded '/' inside a single path variable.
    @GetMapping("/{mac}/{vlan}")
    OnosHost get(@PathVariable("mac") String mac, @PathVariable("vlan") String vlan);
}
