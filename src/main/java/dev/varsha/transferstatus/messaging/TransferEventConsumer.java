package dev.varsha.transferstatus.messaging;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.reactive.messaging.Incoming;

import dev.varsha.transferstatus.event.TransferEventParser;
import dev.varsha.transferstatus.service.ApplyOutcome;
import dev.varsha.transferstatus.service.TransferStatusService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.smallrye.common.annotation.Blocking;

/**
 * Consumes transfers.events.
 *
 * <p>Quarkus concept: SmallRye Reactive Messaging. {@code @Incoming("transfer-events")}
 * names a <em>channel</em>; application.properties maps that channel to the Kafka
 * topic, so the code never mentions Kafka (unlike Spring's {@code @KafkaListener}).
 * If the method throws, the message is nacked and the configured failure strategy
 * (here: dead-letter-queue) sends it to the dead letter topic with the exception
 * message in the {@code dead-letter-reason} header.
 *
 * <p>Quarkus concept: {@code @Blocking}. Messaging methods can run on the Vert.x
 * event loop, which must never block. Database work is blocking, so this method
 * is moved to a worker thread.
 *
 * <p>Metrics: one Micrometer counter, {@code transfer.events}, tagged with
 * {@code outcome} = processed, duplicate or rejected. Prometheus shows it as
 * {@code transfer_events_total{outcome="..."}} at /q/metrics.
 */
@ApplicationScoped
public class TransferEventConsumer {

    private final TransferEventParser parser;
    private final TransferStatusService service;
    private final Counter processed;
    private final Counter duplicate;
    private final Counter rejected;

    @Inject
    public TransferEventConsumer(TransferEventParser parser, TransferStatusService service, MeterRegistry registry) {
        this.parser = parser;
        this.service = service;
        this.processed = counter(registry, "processed");
        this.duplicate = counter(registry, "duplicate");
        this.rejected = counter(registry, "rejected");
    }

    @Incoming("transfer-events")
    @Blocking
    public void consume(String payload) {
        ApplyOutcome outcome;
        try {
            outcome = service.apply(parser.parse(payload));
        } catch (RuntimeException e) {
            // Rethrown so the message is nacked and goes to the dead letter topic.
            rejected.increment();
            throw e;
        }
        (outcome == ApplyOutcome.APPLIED ? processed : duplicate).increment();
    }

    private static Counter counter(MeterRegistry registry, String outcome) {
        return Counter.builder("transfer.events")
                .description("Transfer events consumed, by outcome")
                .tag("outcome", outcome)
                .register(registry);
    }
}
