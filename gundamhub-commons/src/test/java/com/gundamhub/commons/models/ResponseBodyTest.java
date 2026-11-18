package com.gundamhub.commons.models;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ResponseBodyTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void shouldOmitErrorWhenSuccessful() {
        JsonNode json = mapper.valueToTree(ResponseBody.ok("deck"));

        assertThat(json.get("status").asInt()).isEqualTo(200);
        assertThat(json.get("payload").asString()).isEqualTo("deck");
        assertThat(json.has("error")).isFalse();
        assertThat(json.get("warnings").isArray()).isTrue();
    }

    @Test
    void shouldOmitPayloadWhenError() {
        ErrorDetail error = new ErrorDetail("DCK-0411", "dup", "That name is taken.", 1L);

        JsonNode json = mapper.valueToTree(ResponseBody.error(409, error));

        assertThat(json.get("status").asInt()).isEqualTo(409);
        assertThat(json.get("error").get("errorCode").asString()).isEqualTo("DCK-0411");
        assertThat(json.has("payload")).isFalse();
    }

    @Test
    void shouldCopyWarningsWhenGiven() {
        List<String> warnings = new ArrayList<>(List.of("Deck uses a banned card"));
        ResponseBody<String> body = ResponseBody.withWarnings(201, "deck", warnings);
        warnings.clear();

        assertThat(body.warnings()).containsExactly("Deck uses a banned card");
        assertThat(ResponseBody.of(201, "deck").status()).isEqualTo(201);
        assertThat(new ResponseBody<>(200, null, "x", null).warnings()).isEmpty();
    }
}
