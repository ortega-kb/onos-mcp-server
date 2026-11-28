package com.ortegakb.onos_mcp_server.support;

import java.util.List;

/**
 * One page of a list returned to the model. {@code total} and {@code hasMore} tell the
 * model whether it is looking at everything or should narrow its filters / page further.
 */
public record Page<T>(int total, int offset, int limit, boolean hasMore, List<T> items) {

    public static <T> Page<T> of(List<T> all, Integer offset, Integer limit, int defaultLimit, int maxLimit) {
        int from = offset == null ? 0 : offset;
        int size = limit == null ? defaultLimit : limit;
        if (from < 0) {
            throw new InvalidArgumentException("offset must be >= 0 (got " + from + ").", "Use offset=0 for the first page.");
        }
        if (size < 1 || size > maxLimit) {
            throw new InvalidArgumentException("limit must be between 1 and " + maxLimit + " (got " + size + ").",
                    "Narrow the result with filters instead of raising the limit.");
        }
        int total = all.size();
        int start = Math.min(from, total);
        int end = Math.min(start + size, total);
        return new Page<>(total, from, size, end < total, List.copyOf(all.subList(start, end)));
    }
}
