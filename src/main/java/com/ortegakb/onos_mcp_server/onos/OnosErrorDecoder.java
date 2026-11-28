package com.ortegakb.onos_mcp_server.onos;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.codec.ErrorDecoder;

public class OnosErrorDecoder implements ErrorDecoder {

    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final int MAX_BODY_CHARS = 4096;

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();
        String endpoint = endpoint(response.request());
        String onosMessage = onosMessage(response);
        return switch (status) {
            case 404 -> new OnosException.NotFound("Not found in ONOS: " + endpoint + ".",
                    onosMessage == null ? "Check the identifier." : "ONOS says: " + onosMessage);
            case 401, 403 -> new OnosException.Unauthorized(status, endpoint);
            case 400, 409, 412, 415, 422 -> new OnosException.BadRequest(status, endpoint, onosMessage);
            default -> status >= 500
                    ? new OnosException.ServerError(status, endpoint, onosMessage)
                    : FeignException.errorStatus(methodKey, response);
        };
    }

    static String endpoint(Request request) {
        try {
            return request.httpMethod() + " " + URI.create(request.url()).getRawPath();
        }
        catch (IllegalArgumentException e) {
            return request.httpMethod() + " " + request.url();
        }
    }

    private static String onosMessage(Response response) {
        if (response.body() == null) {
            return null;
        }
        try (Reader reader = response.body().asReader(StandardCharsets.UTF_8)) {
            char[] buffer = new char[MAX_BODY_CHARS];
            int read = reader.read(buffer);
            if (read <= 0) {
                return null;
            }
            Matcher matcher = MESSAGE.matcher(new String(buffer, 0, read));
            return matcher.find() ? matcher.group(1) : null;
        }
        catch (IOException e) {
            return null;
        }
    }
}
