package dev.varsha.transferstatus.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import dev.varsha.transferstatus.domain.TransferStatus;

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

    @GET
    @Path("/{id}")
    public TransferView get(@PathParam("id") String id) {
        TransferStatus transfer = TransferStatus.findById(id);
        if (transfer == null) {
            throw new NotFoundException("Transfer " + id + " not found");
        }
        return TransferView.from(transfer);
    }
}
