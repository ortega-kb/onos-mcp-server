package com.ortegakb.onos_mcp_server.support;

/**
 * Base for every error meant to be read by the model.
 * <p>
 * Spring AI turns a tool's {@link RuntimeException} into an MCP error result whose text
 * is {@code message + newline + rootCause.message}. The {@code detail} is therefore
 * carried as the (stack-less) root cause, so the model reads two useful lines, what went
 * wrong and what to do next, instead of the same line twice or a Feign stack trace.
 */
public class ToolException extends RuntimeException {

    public ToolException(String message, String detail) {
        super(message, new Detail(detail == null || detail.isBlank() ? message : detail));
    }

    public String detail() {
        return getCause().getMessage();
    }

    private static final class Detail extends RuntimeException {
        Detail(String message) {
            super(message, null, false, false);
        }
    }
}
