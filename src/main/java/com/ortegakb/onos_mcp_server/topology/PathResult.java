package com.ortegakb.onos_mcp_server.topology;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ortegakb.onos_mcp_server.onos.dto.OnosPath;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PathResult(Endpoint src, Endpoint dst, String note, List<Path> paths) {

    /** {@code attachment} is set when the endpoint is a host resolved to its edge port. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Endpoint(String requested, String deviceId, String attachment) {
    }

    public record Path(double cost, int hops, List<String> links) {

        public static Path from(OnosPath path) {
            List<String> links = path.links() == null ? List.of()
                    : path.links().stream().map(l -> l.src() + " -> " + l.dst()).toList();
            return new Path(path.cost(), links.size(), links);
        }
    }
}
