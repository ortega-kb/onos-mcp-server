package com.ortegakb.onos_mcp_server.flow;

import java.util.List;
import java.util.Map;

import com.ortegakb.onos_mcp_server.onos.dto.OnosFlow;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FlowFormatterTest {

    @Test
    void rendersCriteriaAsTypeValuePairs() {
        var selector = new OnosFlow.Selector(List.of(
                Map.of("type", "IN_PORT", "port", 1),
                Map.of("type", "IPV4_DST", "ip", "10.0.0.2/32")));

        assertThat(FlowFormatter.selector(selector)).isEqualTo("IN_PORT=1, IPV4_DST=10.0.0.2/32");
        assertThat(FlowFormatter.selector(new OnosFlow.Selector(List.of()))).isEqualTo("ANY");
    }

    @Test
    void rendersTreatmentWithSubtypesDeferredAndDrop() {
        var treatment = new OnosFlow.Treatment(
                List.of(Map.of("type", "L2MODIFICATION", "subtype", "VLAN_ID", "vlanId", 10), Map.of("type", "OUTPUT", "port", "2")),
                List.of(Map.of("type", "OUTPUT", "port", "CONTROLLER")),
                true);

        assertThat(FlowFormatter.treatment(treatment))
                .isEqualTo("L2MODIFICATION:VLAN_ID=10, OUTPUT=2, DEFERRED[OUTPUT=CONTROLLER], CLEAR_DEFERRED");
        assertThat(FlowFormatter.treatment(new OnosFlow.Treatment(List.of(), List.of(), null))).isEqualTo("DROP");
    }

    @Test
    void parserOutputRoundTripsThroughTheFormatter() {
        var criteria = FlowRuleParser.criteria(List.of("IN_PORT=1", "ETH_TYPE=0x800"));

        assertThat(FlowFormatter.selector(new OnosFlow.Selector(criteria))).isEqualTo("IN_PORT=1, ETH_TYPE=0x0800");
    }
}
