package com.gundamhub.commons.models;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * The response envelope every GundamHub HTTP endpoint returns.
 *
 * <p>Exactly one of {@code payload} or {@code error} is normally present. {@code warnings} is always
 * serialized, as an empty array when there are none. Request bodies are never wrapped.
 *
 * @param status   the HTTP status code, repeated in the body
 * @param error    the error, or {@code null} on success
 * @param payload  the response data, or {@code null} on error
 * @param warnings non-fatal messages for the caller
 * @param <T>      payload type
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseBody<T>(int status, ErrorDetail error, T payload, List<String> warnings) {

    private static final int OK = 200;

    /** Normalizes {@code warnings} to an immutable, non-null list. */
    public ResponseBody {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }

    /** A 200 response carrying {@code payload}. */
    public static <T> ResponseBody<T> ok(T payload) {
        return new ResponseBody<>(OK, null, payload, List.of());
    }

    /** A successful response with an explicit status, e.g. 201. */
    public static <T> ResponseBody<T> of(int status, T payload) {
        return new ResponseBody<>(status, null, payload, List.of());
    }

    /** A successful response that also carries warnings. */
    public static <T> ResponseBody<T> withWarnings(int status, T payload, List<String> warnings) {
        return new ResponseBody<>(status, null, payload, warnings);
    }

    /** An error response. */
    public static ResponseBody<Void> error(int status, ErrorDetail error) {
        return new ResponseBody<>(status, error, null, List.of());
    }
}
