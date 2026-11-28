package com.ortegakb.onos_mcp_server.onos;

import java.io.IOException;
import java.time.Duration;

import feign.Client;
import feign.Request;
import feign.Response;

/**
 * Retries idempotent GETs on network errors (bounded, linear backoff); never retries
 * writes. Once attempts are exhausted it throws {@link OnosException.Unavailable}
 * instead of Feign's generic RetryableException.
 */
public class RetryingClient implements Client {

    private final Client delegate;
    private final int maxGetAttempts;
    private final Duration backoff;

    public RetryingClient(Client delegate, int maxGetAttempts, Duration backoff) {
        this.delegate = delegate;
        this.maxGetAttempts = Math.max(1, maxGetAttempts);
        this.backoff = backoff;
    }

    @Override
    public Response execute(Request request, Request.Options options) {
        int attempts = request.httpMethod() == Request.HttpMethod.GET ? maxGetAttempts : 1;
        IOException last = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                return delegate.execute(request, options);
            }
            catch (IOException e) {
                last = e;
                if (attempt < attempts) {
                    sleep(backoff.multipliedBy(attempt));
                }
            }
        }
        String cause = last == null || last.getMessage() == null
                ? (last == null ? "unknown I/O error" : last.getClass().getSimpleName())
                : last.getMessage();
        throw new OnosException.Unavailable(OnosErrorDecoder.endpoint(request), cause);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
