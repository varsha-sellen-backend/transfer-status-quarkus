package dev.varsha.transferstatus.messaging;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.reactive.messaging.Incoming;

import dev.varsha.transferstatus.event.TransferEventParser;
import dev.varsha.transferstatus.service.TransferStatusService;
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
 */
@ApplicationScoped
public class TransferEventConsumer {

    @Inject
    TransferEventParser parser;

    @Inject
    TransferStatusService service;

    @Incoming("transfer-events")
    @Blocking
    public void consume(String payload) {
        service.apply(parser.parse(payload));
    }
}
