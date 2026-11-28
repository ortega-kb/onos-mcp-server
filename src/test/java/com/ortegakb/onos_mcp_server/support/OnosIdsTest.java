package com.ortegakb.onos_mcp_server.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OnosIdsTest {

    @Test
    void acceptsDeviceIdsOfAnyScheme() {
        assertThat(OnosIds.deviceId(" of:0000000000000001 ")).isEqualTo("of:0000000000000001");
        assertThat(OnosIds.deviceId("netconf:10.0.0.1:830")).isEqualTo("netconf:10.0.0.1:830");
    }

    @Test
    void rejectsDeviceIdsThatWouldAlterTheUrl() {
        assertThatThrownBy(() -> OnosIds.deviceId("of:1/../../applications"))
                .isInstanceOf(InvalidArgumentException.class)
                .hasMessageContaining("Invalid device ID");
        assertThatThrownBy(() -> OnosIds.deviceId("0000000000000001")).isInstanceOf(InvalidArgumentException.class);
    }

    @Test
    void parsesHostIds() {
        assertThat(OnosIds.hostId("00:00:00:00:00:0a/None")).isEqualTo(new OnosIds.HostKey("00:00:00:00:00:0A", "None"));
        assertThat(OnosIds.hostId("00:00:00:00:00:01")).isEqualTo(new OnosIds.HostKey("00:00:00:00:00:01", "None"));
        assertThat(OnosIds.hostId("00:00:00:00:00:01/100").vlan()).isEqualTo("100");
        assertThatThrownBy(() -> OnosIds.hostId("not-a-mac")).isInstanceOf(InvalidArgumentException.class);
    }

    @Test
    void distinguishesDevicesFromHostMacs() {
        assertThat(OnosIds.isDeviceId("of:0000000000000001")).isTrue();
        assertThat(OnosIds.isDeviceId("aa:bb:cc:dd:ee:ff")).isFalse();
        assertThat(OnosIds.isDeviceId("00:00:00:00:00:01/None")).isFalse();
    }
}
