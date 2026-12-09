package dev.varsha.transferstatus.api;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import dev.varsha.transferstatus.domain.Status;
import dev.varsha.transferstatus.domain.TransferStatus;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;

/**
 * Read API for transfer status.
 *
 * <p>Quarkus concept: Quarkus REST uses standard Jakarta REST annotations
 * ({@code @Path}, {@code @GET}) instead of Spring MVC's {@code @RestController}
 * and {@code @GetMapping}. Resource classes are CDI beans, singletons by default.
 */
@Path("/transfers")
@Produces(MediaType.APPLICATION_JSON)
public class TransferResource {

    static final int DEFAULT_LIMIT = 20;
    static final int MAX_LIMIT = 100;

    private static final Sort NEWEST_FIRST = Sort.descending("updatedAt").and("id", Sort.Direction.Ascending);

    @GET
    @Path("/{id}")
    public TransferView get(@PathParam("id") String id) {
        TransferStatus transfer = TransferStatus.findById(id);
        if (transfer == null) {
            throw new TransferNotFoundException(id);
        }
        return TransferView.from(transfer);
    }

    /**
     * Lists transfers, newest first. Query parameters are taken as strings and
     * parsed here, so that bad input gets a clear 400 problem response (Jakarta
     * REST would otherwise answer 404 for a query parameter it cannot convert).
     */
    @GET
    public List<TransferView> list(@QueryParam("status") String status, @QueryParam("limit") String limit) {
        Page firstPage = Page.ofSize(parseLimit(limit));
        var query = status == null
                ? TransferStatus.<TransferStatus>findAll(NEWEST_FIRST)
                : TransferStatus.<TransferStatus>find("status", NEWEST_FIRST, parseStatus(status));
        return query.page(firstPage).stream().map(TransferView::from).toList();
    }

    private static int parseLimit(String limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        try {
            int value = Integer.parseInt(limit);
            if (value >= 1 && value <= MAX_LIMIT) {
                return value;
            }
        } catch (NumberFormatException e) {
            // fall through to the error below
        }
        throw new InvalidQueryParameterException("limit must be an integer between 1 and " + MAX_LIMIT);
    }

    private static Status parseStatus(String status) {
        try {
            return Status.valueOf(status);
        } catch (IllegalArgumentException e) {
            String allowed = Arrays.stream(Status.values()).map(Enum::name).collect(Collectors.joining(", "));
            throw new InvalidQueryParameterException("status must be one of " + allowed);
        }
    }
}
