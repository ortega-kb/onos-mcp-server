package com.ortegakb.onos_mcp_server.onos.client;

import com.ortegakb.onos_mcp_server.onos.OnosFeignConfig;
import com.ortegakb.onos_mcp_server.onos.dto.OnosIntent;
import com.ortegakb.onos_mcp_server.onos.dto.OnosLink;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPath;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPortStatistics;
import com.ortegakb.onos_mcp_server.onos.dto.OnosTopology;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "onos-topology", url = "${onos.controller.host}", path = "/onos/v1",
        configuration = OnosFeignConfig.class)
public interface OnosTopologyClient {

    @GetMapping("/topology")
    OnosTopology topology();

    @GetMapping("/links")
    OnosLink.Listing links();

    @GetMapping("/paths/{src}/{dst}")
    OnosPath.Listing paths(@PathVariable("src") String srcDeviceId, @PathVariable("dst") String dstDeviceId);

    @GetMapping("/statistics/ports")
    OnosPortStatistics.Listing portStatistics();

    @GetMapping("/statistics/ports/{deviceId}")
    OnosPortStatistics.Listing portStatistics(@PathVariable("deviceId") String deviceId);

    @GetMapping("/intents")
    OnosIntent.Listing intents();
}
