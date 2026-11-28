package com.ortegakb.onos_mcp_server.topology;

import com.ortegakb.onos_mcp_server.onos.dto.OnosLink;

public record LinkSummary(String src, String dst, String type, String state) {

    public static LinkSummary from(OnosLink link) {
        return new LinkSummary(String.valueOf(link.src()), String.valueOf(link.dst()), link.type(), link.state());
    }
}
