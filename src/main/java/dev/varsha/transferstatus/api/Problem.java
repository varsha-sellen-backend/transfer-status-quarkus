package dev.varsha.transferstatus.api;

import jakarta.ws.rs.core.Response;

/**
 * RFC 7807 problem details body. {@code type} is {@code about:blank} for plain
 * HTTP errors, in which case {@code title} is the HTTP reason phrase.
 */
public record Problem(String type, String title, int status, String detail, String instance) {

    public static final String MEDIA_TYPE = "application/problem+json";
    public static final String ABOUT_BLANK = "about:blank";

    public Response toResponse() {
        return Response.status(status).type(MEDIA_TYPE).entity(this).build();
    }
}
