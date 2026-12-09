package dev.varsha.transferstatus.event;

import java.util.Currency;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Validator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Parses and validates raw event JSON.
 *
 * <p>Quarkus concept: CDI with {@code @ApplicationScoped} and {@code @Inject}.
 * This is Quarkus's equivalent of a Spring {@code @Component} with constructor
 * or field injection. Quarkus wires beans at build time (ArC), so injection
 * errors show up when the app is built, not when it starts. The ObjectMapper
 * and Validator are beans that Quarkus already provides and configures.
 */
@ApplicationScoped
public class TransferEventParser {

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Validator validator;

    public TransferEvent parse(String json) {
        TransferEvent event;
        try {
            event = objectMapper.readValue(json, TransferEvent.class);
        } catch (JsonProcessingException e) {
            throw new InvalidEventException("malformed event: " + e.getOriginalMessage());
        }
        if (event == null) {
            throw new InvalidEventException("malformed event: empty payload");
        }
        var violations = validator.validate(event);
        if (!violations.isEmpty()) {
            throw new InvalidEventException(violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("; ")));
        }
        if (!isIsoCurrency(event.currency())) {
            throw new InvalidEventException("currency must be an ISO 4217 code, was '" + event.currency() + "'");
        }
        return event;
    }

    private static boolean isIsoCurrency(String code) {
        try {
            return Currency.getInstance(code).getCurrencyCode().equals(code);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
