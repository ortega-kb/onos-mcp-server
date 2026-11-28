package com.ortegakb.onos_mcp_server.support;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageTest {

    private final List<Integer> items = IntStream.range(0, 7).boxed().toList();

    @Test
    void slicesAndReportsRemainingItems() {
        Page<Integer> page = Page.of(items, 2, 3, 50, 100);

        assertThat(page.items()).containsExactly(2, 3, 4);
        assertThat(page.total()).isEqualTo(7);
        assertThat(page.hasMore()).isTrue();
        assertThat(Page.of(items, 5, 3, 50, 100).hasMore()).isFalse();
        assertThat(Page.of(items, 10, 3, 50, 100).items()).isEmpty();
    }

    @Test
    void appliesDefaultsAndBounds() {
        assertThat(Page.of(items, null, null, 4, 100).items()).hasSize(4);
        assertThatThrownBy(() -> Page.of(items, 0, 101, 50, 100)).isInstanceOf(InvalidArgumentException.class);
        assertThatThrownBy(() -> Page.of(items, -1, 10, 50, 100)).isInstanceOf(InvalidArgumentException.class);
    }
}
