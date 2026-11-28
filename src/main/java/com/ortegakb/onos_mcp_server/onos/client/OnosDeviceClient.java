package com.ortegakb.onos_mcp_server.onos.client;

import com.ortegakb.onos_mcp_server.onos.OnosFeignConfig;
import com.ortegakb.onos_mcp_server.onos.dto.OnosDevice;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPort;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "onos-devices", url = "${onos.controller.host}", path = "/onos/v1/devices",
        configuration = OnosFeignConfig.class)
public interface OnosDeviceClient {

    @GetMapping
    OnosDevice.Listing list();

    @GetMapping("/{id}")
    OnosDevice get(@PathVariable("id") String id);

    @GetMapping("/{id}/ports")
    OnosPort.Listing ports(@PathVariable("id") String id);
}
