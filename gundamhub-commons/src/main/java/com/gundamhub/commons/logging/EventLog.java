package com.gundamhub.commons.logging;

import com.gundamhub.commons.exceptions.ErrorCode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import reactor.util.context.ContextView;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Builds one structured JSON log event. Use it as the log message:
 *
 * <pre>{@code
 * log.error(EventLog.toError(ErrorCodes.DECK_NOT_FOUND, "Deck lookup failed"));
 * log.info(EventLog.info("deck.saved").with("deckId", id).withContext(ctx).toJson());
 * }</pre>
 *
 * <p>Never put tokens, authorization headers or request bodies into an event.
 */
public final class EventLog {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final Map<String, Object> fields = new LinkedHashMap<>();
    private final Map<String, Object> context = new TreeMap<>();

    private EventLog(String level, String event) {
        fields.put("level", level);
        fields.put("event", event);
        fields.put("time", Instant.now().toString());
    }

    /** An informational event, e.g. {@code deck.saved}. */
    public static EventLog info(String event) {
        return new EventLog("INFO", event);
    }

    /** A warning event, e.g. an upstream timeout. */
    public static EventLog warn(String event) {
        return new EventLog("WARN", event);
    }

    /** An error event for {@code code}. */
    public static EventLog error(ErrorCode code, String message) {
        EventLog log = new EventLog("ERROR", "error");
        log.fields.put("errorCode", code.code());
        log.fields.put("message", message);
        return log;
    }

    /** A counter event, for values a log pipeline turns into a metric. */
    public static EventLog counter(String name, long value) {
        EventLog log = new EventLog("INFO", "counter");
        log.fields.put("counter", name);
        log.fields.put("value", value);
        return log;
    }

    /** Shortcut for {@code error(code, message).toJson()}, matching the house spec's helper. */
    public static String toError(ErrorCode code, String message) {
        return error(code, message).toJson();
    }

    /** Adds a field to the event's {@code context} map. Null values are skipped. */
    public EventLog with(String key, Object value) {
        if (value != null) {
            context.put(key, value);
        }
        return this;
    }

    /** Adds every {@link LogContext} field from the Reactor Context. */
    public EventLog withContext(ContextView reactorContext) {
        context.putAll(LogContext.fields(reactorContext));
        return this;
    }

    /** The event as one line of JSON. */
    public String toJson() {
        Map<String, Object> event = new LinkedHashMap<>(fields);
        if (!context.isEmpty()) {
            event.put("context", context);
        }
        try {
            return MAPPER.writeValueAsString(event);
        } catch (JacksonException e) {
            return "{\"level\":\"ERROR\",\"event\":\"eventlog.serialization_failed\"}";
        }
    }
}
