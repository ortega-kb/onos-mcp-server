package com.ortegakb.onos_mcp_server.onos.client;

import com.ortegakb.onos_mcp_server.onos.OnosFeignConfig;
import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;
import com.ortegakb.onos_mcp_server.onos.dto.OnosFlowPost;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "onos-flows", url = "${onos.controller.host}", path = "/onos/v1/flows",
        configuration = OnosFeignConfig.class)
public interface OnosFlowClient {

    @GetMapping
    OnosFlow.Listing list();

    @GetMapping("/{deviceId}")
    OnosFlow.Listing listByDevice(@PathVariable("deviceId") String deviceId);

    @GetMapping("/application/{appId}")
    OnosFlow.Listing listByApplication(@PathVariable("appId") String appId);

    // ONOS answers 201 with the new flow URL in the Location header.
    @PostMapping("/{deviceId}")
    ResponseEntity<Void> create(@PathVariable("deviceId") String deviceId,
            @RequestParam(value = "appId", required = false) String appId,
            @RequestBody OnosFlowPost flow);

    @DeleteMapping("/{deviceId}/{flowId}")
    void delete(@PathVariable("deviceId") String deviceId, @PathVariable("flowId") String flowId);
}
