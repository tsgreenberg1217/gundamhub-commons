package com.gundamhub.commons.logging;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

/**
 * Business identifiers carried in the Reactor Context for logging. The house spec forbids MDC and
 * ThreadLocals in reactive code, so ids travel with the subscription instead:
 *
 * <pre>{@code
 * return deckService.find(deckId)
 *         .contextWrite(LogContext.with("deckId", deckId));
 * }</pre>
 *
 * <p>Entries are stored under a {@code log.} prefix so they can't collide with other context keys.
 */
public final class LogContext {

    /** Correlation id for one request, set by {@code RequestContextWebFilter}. */
    public static final String CORRELATION_ID = "correlationId";

    /** The account id forwarded by the gateway, set by {@code RequestContextWebFilter}. */
    public static final String ACCOUNT_ID = "accountId";

    private static final String PREFIX = "log.";

    private LogContext() {
    }

    /** A {@code contextWrite} function that adds one logging field; null values are ignored. */
    public static Function<Context, Context> with(String key, String value) {
        return context -> value == null ? context : context.put(PREFIX + key, value);
    }

    /** All logging fields in {@code context}, sorted by name. */
    public static Map<String, String> fields(ContextView context) {
        Map<String, String> fields = new TreeMap<>();
        context.stream()
                .filter(entry -> entry.getKey() instanceof String key && key.startsWith(PREFIX))
                .forEach(entry -> fields.put(
                        ((String) entry.getKey()).substring(PREFIX.length()), String.valueOf(entry.getValue())));
        return fields;
    }

    /** The logging fields of the current subscription. */
    public static Mono<Map<String, String>> current() {
        return Mono.deferContextual(context -> Mono.just(fields(context)));
    }
}
