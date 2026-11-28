package com.ortegakb.onos_mcp_server.onos.client;

import com.ortegakb.onos_mcp_server.onos.OnosFeignConfig;
import com.ortegakb.onos_mcp_server.onos.dto.OnosApplication;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "onos-applications", url = "${onos.controller.host}", path = "/onos/v1/applications",
        configuration = OnosFeignConfig.class)
public interface OnosApplicationClient {

    @GetMapping
    OnosApplication.Listing list();

    @GetMapping("/{name}")
    OnosApplication get(@PathVariable("name") String name);

    @PostMapping("/{name}/active")
    void activate(@PathVariable("name") String name);

    @DeleteMapping("/{name}/active")
    void deactivate(@PathVariable("name") String name);
}
