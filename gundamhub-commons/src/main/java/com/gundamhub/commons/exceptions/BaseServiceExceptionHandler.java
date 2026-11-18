package com.gundamhub.commons.exceptions;

import com.gundamhub.commons.logging.EventLog;
import com.gundamhub.commons.models.ErrorDetail;
import com.gundamhub.commons.models.ResponseBody;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.MissingRequestValueException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * The shared mapping from exceptions to {@link ResponseBody} errors, following
 * backend-service-practices.md section 3. Each service declares exactly one subclass:
 *
 * <pre>{@code
 * @RestControllerAdvice
 * public class ServiceExceptionHandler extends BaseServiceExceptionHandler {
 * }
 * }</pre>
 *
 * <p>Only the {@link Throwable} handler logs a stack trace; every other error is logged as one structured
 * warning. Unexpected errors never put their own message in the response.
 */
public abstract class BaseServiceExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(BaseServiceExceptionHandler.class);
    private static final int NOT_FOUND = 404;
    private static final int SERVER_ERROR_CLASS = 5;

    /** Exceptions the service threw on purpose: status and code come from the exception. */
    @ExceptionHandler(ServiceException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleServiceException(
            ServiceException ex, ServerWebExchange exchange) {
        return respond(ex.getHttpStatus(), ex.toError(), exchange);
    }

    /** {@code @Valid} request body failures: 422. */
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleBindException(
            WebExchangeBindException ex, ServerWebExchange exchange) {
        String message = ex.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return respond(CommonErrorCodes.VALIDATION_FAILED, message, exchange);
    }

    /** Constraint failures on handler parameters, e.g. {@code @Min} on a query parameter: 422. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleMethodValidation(
            HandlerMethodValidationException ex, ServerWebExchange exchange) {
        String message = ex.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining("; "));
        return respond(CommonErrorCodes.VALIDATION_FAILED, message, exchange);
    }

    /** A required header, query parameter or path variable is missing: 400. */
    @ExceptionHandler(MissingRequestValueException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleMissingValue(
            MissingRequestValueException ex, ServerWebExchange exchange) {
        return respond(CommonErrorCodes.MISSING_REQUEST_VALUE, ex.getReason(), exchange);
    }

    /** Unreadable input such as malformed JSON or a value of the wrong type: 400. */
    @ExceptionHandler(ServerWebInputException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleInput(
            ServerWebInputException ex, ServerWebExchange exchange) {
        return respond(CommonErrorCodes.MALFORMED_REQUEST, ex.getReason(), exchange);
    }

    /** Framework status errors, e.g. no route matched (404) or method not allowed (405). */
    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleResponseStatus(
            ResponseStatusException ex, ServerWebExchange exchange) {
        int status = ex.getStatusCode().value();
        ErrorCode code;
        if (status == NOT_FOUND) {
            code = CommonErrorCodes.NOT_FOUND;
        } else if (status / 100 == SERVER_ERROR_CLASS) {
            code = CommonErrorCodes.INTERNAL_ERROR;
        } else {
            code = CommonErrorCodes.REQUEST_REJECTED;
        }
        return respond(status, detail(code, ex.getReason()), exchange);
    }

    /** A circuit breaker is open, so the call wasn't attempted: 503. */
    @ExceptionHandler(CallNotPermittedException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleOpenCircuit(
            CallNotPermittedException ex, ServerWebExchange exchange) {
        return respond(CommonErrorCodes.DEPENDENCY_UNAVAILABLE,
                "Circuit breaker '" + ex.getCausingCircuitBreakerName() + "' is open", exchange);
    }

    /** A time limiter or database call timed out: 503. */
    @ExceptionHandler(TimeoutException.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleTimeout(TimeoutException ex, ServerWebExchange exchange) {
        return respond(CommonErrorCodes.DEPENDENCY_TIMEOUT, "A dependency call timed out", exchange);
    }

    /** Anything unexpected: 500 with a generic message. The only handler that logs a stack trace. */
    @ExceptionHandler(Throwable.class)
    public Mono<ResponseEntity<ResponseBody<Void>>> handleUnexpected(Throwable ex, ServerWebExchange exchange) {
        ErrorDetail error = detail(CommonErrorCodes.INTERNAL_ERROR, "Unexpected error");
        return Mono.deferContextual(context -> {
            LOG.error(EventLog.error(CommonErrorCodes.INTERNAL_ERROR, ex.getClass().getName())
                    .with("method", exchange.getRequest().getMethod().name())
                    .with("path", exchange.getRequest().getPath().value())
                    .withContext(context)
                    .toJson(), ex);
            return Mono.just(entity(CommonErrorCodes.INTERNAL_ERROR.httpStatus(), error));
        });
    }

    private Mono<ResponseEntity<ResponseBody<Void>>> respond(
            ErrorCode code, String message, ServerWebExchange exchange) {
        return respond(code.httpStatus(), detail(code, message), exchange);
    }

    private Mono<ResponseEntity<ResponseBody<Void>>> respond(
            int status, ErrorDetail error, ServerWebExchange exchange) {
        return Mono.deferContextual(context -> {
            LOG.warn(EventLog.warn("request.failed")
                    .with("status", status)
                    .with("errorCode", error.errorCode())
                    .with("message", error.message())
                    .with("method", exchange.getRequest().getMethod().name())
                    .with("path", exchange.getRequest().getPath().value())
                    .withContext(context)
                    .toJson());
            return Mono.just(entity(status, error));
        });
    }

    private static ErrorDetail detail(ErrorCode code, String message) {
        return new ErrorDetail(code.code(), message, code.userMessage(), System.currentTimeMillis());
    }

    // Always JSON: an endpoint that produces text/event-stream must still answer errors raised before the
    // stream starts with the JSON envelope, not an SSE frame (aimuro-api.md).
    private static ResponseEntity<ResponseBody<Void>> entity(int status, ErrorDetail error) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ResponseBody.error(status, error));
    }
}
