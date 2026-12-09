package dev.varsha.transferstatus.api;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * Turns every exception that reaches the REST layer into an RFC 7807 response.
 *
 * <p>Quarkus concept: {@code @ServerExceptionMapper} methods are the Quarkus REST
 * equivalent of Spring's {@code @ControllerAdvice} + {@code @ExceptionHandler}.
 * Quarkus picks the mapper for the most specific exception type and can inject
 * request objects such as {@link UriInfo} as method parameters.
 */
public class ProblemMappers {

    private static final Logger LOG = Logger.getLogger(ProblemMappers.class);

    @ServerExceptionMapper
    public Response transferNotFound(TransferNotFoundException e, UriInfo uri) {
        return new Problem("urn:problem-type:transfer-not-found", "Transfer not found", 404,
                e.getMessage(), path(uri)).toResponse();
    }

    @ServerExceptionMapper
    public Response invalidQueryParameter(InvalidQueryParameterException e, UriInfo uri) {
        return new Problem("urn:problem-type:invalid-query-parameter", "Invalid query parameter", 400,
                e.getMessage(), path(uri)).toResponse();
    }

    /** Errors Quarkus raises itself: unknown path (404), wrong method (405), and so on. */
    @ServerExceptionMapper
    public Response webApplication(WebApplicationException e, UriInfo uri) {
        Response.StatusType status = e.getResponse().getStatusInfo();
        return new Problem(Problem.ABOUT_BLANK, status.getReasonPhrase(), status.getStatusCode(),
                null, path(uri)).toResponse();
    }

    /** Anything unexpected: log it, but never leak internal details to the client. */
    @ServerExceptionMapper
    public Response unexpected(Exception e, UriInfo uri) {
        LOG.error("Unexpected error handling " + path(uri), e);
        return new Problem(Problem.ABOUT_BLANK, "Internal Server Error", 500,
                null, path(uri)).toResponse();
    }

    private static String path(UriInfo uri) {
        return uri.getRequestUri().getRawPath();
    }
}
