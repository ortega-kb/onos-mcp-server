package com.ortegakb.onos_mcp_server.config;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Guards the MCP endpoint.
 * <ul>
 * <li>Origin validation, required by the MCP Streamable HTTP spec to block DNS
 * rebinding: requests sent by a browser from a non-allowed origin are rejected.</li>
 * <li>Optional API key, checked in constant time.</li>
 * </ul>
 */
public class McpAccessFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(McpAccessFilter.class);
    private static final Set<String> LOOPBACK_HOSTS = Set.of("localhost", "127.0.0.1", "[::1]", "::1");
    static final String API_KEY_HEADER = "X-API-Key";

    private final McpAccessProperties properties;
    private final byte[] expectedKey;

    public McpAccessFilter(McpAccessProperties properties, String serverAddress) {
        this.properties = properties;
        this.expectedKey = properties.apiKeyRequired()
                ? properties.apiKey().getBytes(StandardCharsets.UTF_8)
                : null;
        if (!properties.apiKeyRequired() && !isLoopback(serverAddress)) {
            log.warn("MCP endpoint is exposed on '{}' without an API key. Set MCP_API_KEY to protect it.",
                    serverAddress == null || serverAddress.isBlank() ? "all interfaces" : serverAddress);
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !isAllowedOrigin(origin)) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "Origin not allowed: " + origin);
            return;
        }
        if (expectedKey != null && !hasValidKey(request)) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid API key");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isAllowedOrigin(String origin) {
        if (!properties.allowedOrigins().isEmpty()) {
            return properties.allowedOrigins().contains(origin);
        }
        try {
            String host = URI.create(origin).getHost();
            return host != null && LOOPBACK_HOSTS.contains(host.toLowerCase());
        }
        catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean hasValidKey(HttpServletRequest request) {
        String provided = request.getHeader(API_KEY_HEADER);
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (provided == null && authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            provided = authorization.substring(7).trim();
        }
        return provided != null
                && MessageDigest.isEqual(expectedKey, provided.getBytes(StandardCharsets.UTF_8));
    }

    private static void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
    }

    private static boolean isLoopback(String address) {
        if (address == null || address.isBlank()) {
            return false;
        }
        try {
            return InetAddress.getByName(address).isLoopbackAddress();
        }
        catch (UnknownHostException e) {
            return false;
        }
    }
}
