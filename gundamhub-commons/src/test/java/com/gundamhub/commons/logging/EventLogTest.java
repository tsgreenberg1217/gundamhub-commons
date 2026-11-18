package com.gundamhub.commons.logging;

import static org.assertj.core.api.Assertions.assertThat;

import com.gundamhub.commons.exceptions.CommonErrorCodes;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.util.context.Context;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class EventLogTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void shouldWriteErrorEventWhenToErrorCalled() {
        JsonNode json = mapper.readTree(EventLog.toError(CommonErrorCodes.NOT_FOUND, "Deck missing"));

        assertThat(json.get("level").asString()).isEqualTo("ERROR");
        assertThat(json.get("errorCode").asString()).isEqualTo("GEN-0404");
        assertThat(json.get("message").asString()).isEqualTo("Deck missing");
        assertThat(json.has("time")).isTrue();
        assertThat(json.has("context")).isFalse();
    }

    @Test
    void shouldIncludeContextFieldsWhenAdded() {
        Context reactorContext = LogContext.with(LogContext.CORRELATION_ID, "c-1").apply(Context.empty());

        JsonNode json = mapper.readTree(EventLog.info("deck.saved")
                .with("deckId", "d-9")
                .with("ignored", null)
                .withContext(reactorContext)
                .toJson());

        assertThat(json.get("event").asString()).isEqualTo("deck.saved");
        assertThat(json.get("context").get("deckId").asString()).isEqualTo("d-9");
        assertThat(json.get("context").get("correlationId").asString()).isEqualTo("c-1");
        assertThat(json.get("context").has("ignored")).isFalse();
    }

    @Test
    void shouldWriteCounterAndWarnEvents() {
        JsonNode counter = mapper.readTree(EventLog.counter("cache.miss", 3).toJson());
        JsonNode warn = mapper.readTree(EventLog.warn("upstream.timeout").toJson());

        assertThat(counter.get("counter").asString()).isEqualTo("cache.miss");
        assertThat(counter.get("value").asLong()).isEqualTo(3);
        assertThat(warn.get("level").asString()).isEqualTo("WARN");
    }

    @Test
    void shouldReadOnlyPrefixedFieldsFromReactorContext() {
        Mono<java.util.Map<String, String>> fields = LogContext.current()
                .contextWrite(LogContext.with("deckId", "d-1"))
                .contextWrite(LogContext.with("skipped", null))
                .contextWrite(Context.of("unrelated", "value"));

        StepVerifier.create(fields)
                .assertNext(map -> assertThat(map).containsExactlyEntriesOf(java.util.Map.of("deckId", "d-1")))
                .verifyComplete();
    }
}
