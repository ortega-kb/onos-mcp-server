package com.ortegakb.onos_mcp_server.flow;

import java.util.List;
import java.util.Map;

import com.ortegakb.onos_mcp_server.support.InvalidArgumentException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlowRuleParserTest {

    @Test
    void mapsEachCriterionToTheOnosFieldName() {
        var criteria = FlowRuleParser.criteria(List.of("IN_PORT=1", "ETH_DST=aa:bb:cc:dd:ee:ff", "VLAN_VID=10"));

        assertThat(criteria).containsExactly(
                Map.of("type", "IN_PORT", "port", 1L),
                Map.of("type", "ETH_DST", "mac", "AA:BB:CC:DD:EE:FF"),
                Map.of("type", "VLAN_VID", "vlanId", 10L));
    }

    @Test
    void addsEthTypeAndIpProtoPrerequisites() {
        var criteria = FlowRuleParser.criteria(List.of("IPV4_DST=10.0.0.2", "TCP_DST=80"));

        assertThat(criteria).containsExactly(
                Map.of("type", "ETH_TYPE", "ethType", "0x0800"),
                Map.of("type", "IPV4_DST", "ip", "10.0.0.2/32"),
                Map.of("type", "TCP_DST", "tcpPort", 80L),
                Map.of("type", "IP_PROTO", "protocol", 6));
    }

    @Test
    void acceptsAliasesAndColonSeparator() {
        var criteria = FlowRuleParser.criteria(List.of("ETH_TYPE:ARP", "IP_PROTO=udp"));

        assertThat(criteria).containsExactly(
                Map.of("type", "ETH_TYPE", "ethType", "0x0806"),
                Map.of("type", "IP_PROTO", "protocol", 17L));
    }

    @Test
    void parsesActions() {
        var instructions = FlowRuleParser.instructions(List.of("SET_VLAN=20", "OUTPUT=controller", "OUTPUT=3"));

        assertThat(instructions).containsExactly(
                Map.of("type", "L2MODIFICATION", "subtype", "VLAN_ID", "vlanId", 20L),
                Map.of("type", "OUTPUT", "port", "CONTROLLER"),
                Map.of("type", "OUTPUT", "port", 3L));
        assertThat(FlowRuleParser.instructions(List.of("DROP"))).containsExactly(Map.of("type", "NOACTION"));
    }

    @Test
    void rejectsUnsafeOrInvalidInput() {
        assertThatThrownBy(() -> FlowRuleParser.criteria(List.of()))
                .isInstanceOf(InvalidArgumentException.class).hasMessageContaining("at least one match");
        assertThatThrownBy(() -> FlowRuleParser.criteria(List.of("FOO=1")))
                .isInstanceOf(InvalidArgumentException.class).hasMessageContaining("Unsupported match criterion");
        assertThatThrownBy(() -> FlowRuleParser.criteria(List.of("IN_PORT=1", "IN_PORT=2")))
                .hasMessageContaining("given twice");
        assertThatThrownBy(() -> FlowRuleParser.criteria(List.of("TCP_DST=70000")))
                .hasMessageContaining("Invalid value for TCP_DST");
        assertThatThrownBy(() -> FlowRuleParser.instructions(List.of("DROP", "OUTPUT=1")))
                .hasMessageContaining("DROP cannot be combined");
    }
}
