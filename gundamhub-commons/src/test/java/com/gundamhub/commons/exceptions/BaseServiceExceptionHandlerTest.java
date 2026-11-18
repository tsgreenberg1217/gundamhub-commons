package com.gundamhub.commons.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import com.gundamhub.commons.logging.LogContext;
import com.gundamhub.commons.web.GatewayHeaders;
import com.gundamhub.commons.web.RequestContextWebFilter;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class BaseServiceExceptionHandlerTest {

    private static ValidatorFactory validatorFactory;
    private static WebTestClient client;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        client = WebTestClient.bindToController(new TestController())
                .controllerAdvice(new TestExceptionHandler())
                .validator(new SpringValidatorAdapter(validatorFactory.getValidator()))
                .webFilter(new RequestContextWebFilter())
                .build();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldUseErrorCodeStatusWhenServiceExceptionThrown() {
        client.get().uri("/not-found").exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.error.errorCode").isEqualTo("GEN-0404")
                .jsonPath("$.error.message").isEqualTo("Deck 42 not found")
                .jsonPath("$.error.userMessage").isNotEmpty()
                .jsonPath("$.warnings").isArray()
                .jsonPath("$.payload").doesNotExist();
    }

    @Test
    void shouldReturn422WhenValidationExceptionEmittedReactively() {
        client.get().uri("/invalid").exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0403");
    }

    @Test
    void shouldReturn422WithFieldNamesWhenBodyFailsBeanValidation() {
        client.post().uri("/decks").contentType(MediaType.APPLICATION_JSON).bodyValue("{\"name\":\"\"}")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
                .expectBody()
                .jsonPath("$.error.errorCode").isEqualTo("GEN-0403")
                .jsonPath("$.error.message").value(message -> assertThat((String) message).startsWith("name:"));
    }

    @Test
    void shouldReturn422WhenQueryParameterFailsConstraint() {
        client.get().uri("/page?size=0").exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0403");
    }

    @Test
    void shouldReturn400WhenBodyIsMalformed() {
        client.post().uri("/decks").contentType(MediaType.APPLICATION_JSON).bodyValue("{not json")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0401");
    }

    @Test
    void shouldReturn400WhenRequiredParameterMissing() {
        client.get().uri("/page").exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0402");
    }

    @Test
    void shouldReturn503WhenCircuitBreakerIsOpen() {
        client.get().uri("/circuit-open").exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.error.errorCode").isEqualTo("GEN-0502")
                .jsonPath("$.error.message").isEqualTo("Circuit breaker 'card-service' is open");
    }

    @Test
    void shouldReturn503WhenDependencyTimesOut() {
        client.get().uri("/timeout").exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0503");
    }

    @Test
    void shouldHideDetailsWhenErrorIsUnexpected() {
        client.get().uri("/boom").exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
                .expectBody()
                .jsonPath("$.error.errorCode").isEqualTo("GEN-0501")
                .jsonPath("$.error.message").isEqualTo("Unexpected error");
    }

    @Test
    void shouldMapFrameworkStatusErrors() {
        client.get().uri("/conflict").exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0405");
        client.get().uri("/missing-route").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0404");
        client.get().uri("/server-status").exchange()
                .expectStatus().isEqualTo(HttpStatus.BAD_GATEWAY)
                .expectBody().jsonPath("$.error.errorCode").isEqualTo("GEN-0501");
    }

    @Test
    void shouldAnswerJsonWhenStreamingEndpointFailsBeforeStreamStarts() {
        client.get().uri("/stream")
                .header("Accept", "text/event-stream, application/json")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.error.errorCode").isEqualTo("GEN-0405");
    }

    @Test
    void shouldCarryGatewayIdsInReactorContext() {
        client.get().uri("/context")
                .header(GatewayHeaders.CORRELATION_ID, "abc-123")
                .header(GatewayHeaders.ACCOUNT_ID, "user-7")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(GatewayHeaders.CORRELATION_ID, "abc-123")
                .expectBody()
                .jsonPath("$.correlationId").isEqualTo("abc-123")
                .jsonPath("$.accountId").isEqualTo("user-7");
    }

    @Test
    void shouldReplaceUnsafeCorrelationIdAndDropUnsafeAccountId() {
        client.get().uri("/context")
                .header(GatewayHeaders.CORRELATION_ID, "bad id\nforged")
                .header(GatewayHeaders.ACCOUNT_ID, "<script>")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().value(GatewayHeaders.CORRELATION_ID, id -> assertThat(id).hasSize(36))
                .expectBody()
                .jsonPath("$.accountId").doesNotExist();
    }

    @RestControllerAdvice
    static class TestExceptionHandler extends BaseServiceExceptionHandler {
    }

    record DeckRequest(@NotBlank String name) {
    }

    // No @Validated here: Spring only applies its built-in parameter validation to controllers without it.
    @RestController
    static class TestController {

        @GetMapping("/not-found")
        Mono<String> notFound() {
            throw new NotFoundException("Deck 42 not found");
        }

        @GetMapping("/invalid")
        Mono<String> invalid() {
            return Mono.error(new ValidationException("Deck has 51 cards"));
        }

        @PostMapping("/decks")
        Mono<String> create(@Valid @RequestBody DeckRequest request) {
            return Mono.just(request.name());
        }

        @GetMapping("/page")
        Mono<Integer> page(@RequestParam @Min(1) int size) {
            return Mono.just(size);
        }

        @GetMapping("/circuit-open")
        Mono<String> circuitOpen() {
            return Mono.error(CallNotPermittedException.createCallNotPermittedException(
                    CircuitBreaker.ofDefaults("card-service")));
        }

        @GetMapping("/timeout")
        Mono<String> timeout() {
            return Mono.error(new TimeoutException("card-service"));
        }

        @GetMapping("/boom")
        Mono<String> boom() {
            return Mono.error(new IllegalStateException("password=secret"));
        }

        @GetMapping("/conflict")
        Mono<String> conflict() {
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "Already exists"));
        }

        @GetMapping("/server-status")
        Mono<String> serverStatus() {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        }

        @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
        Flux<String> stream() {
            return Flux.error(new ResponseStatusException(HttpStatus.CONFLICT, "Answer already in progress"));
        }

        @GetMapping("/context")
        Mono<Map<String, String>> context() {
            return LogContext.current();
        }
    }
}
