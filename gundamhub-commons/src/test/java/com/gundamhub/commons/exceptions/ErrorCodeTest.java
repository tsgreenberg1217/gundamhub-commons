package com.gundamhub.commons.exceptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gundamhub.commons.models.ErrorDetail;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ErrorCodeTest {

    @ParameterizedTest
    @EnumSource(CommonErrorCodes.class)
    void shouldBeWellFormedWhenCommonCode(CommonErrorCodes code) {
        assertThat(code.isWellFormed()).as(code.code()).isTrue();
        assertThat(code.userMessage()).isNotBlank();
    }

    @Test
    void shouldRejectCodeWhenStatusClassDoesNotMatch() {
        assertThat(code("DCK-0401", 500).isWellFormed()).isFalse();
        assertThat(code("deck-0401", 400).isWellFormed()).isFalse();
        assertThat(code("DCK-0601", 600).isWellFormed()).isFalse();
        assertThat(code("DCK-0511", 503).isWellFormed()).isTrue();
    }

    @Test
    void shouldBuildErrorDetailWhenConverted() {
        ServiceException ex = new ServiceException(code("DCK-0411", 409), "Deck name already used");

        ErrorDetail error = ex.toError();

        assertThat(ex.getHttpStatus()).isEqualTo(409);
        assertThat(ex.getErrorCode().code()).isEqualTo("DCK-0411");
        assertThat(error.errorCode()).isEqualTo("DCK-0411");
        assertThat(error.message()).isEqualTo("Deck name already used");
        assertThat(error.userMessage()).isEqualTo("user message");
        assertThat(error.time()).isPositive();
    }

    @Test
    void shouldAcceptDomainCodeWhenValidationCodeIs422() {
        ValidationException ex = new ValidationException(code("DCK-0412", 422), "Too many colors");

        assertThat(ex.getHttpStatus()).isEqualTo(422);
    }

    @Test
    void shouldRejectValidationCodeWhenNot422() {
        assertThatThrownBy(() -> {
            throw new ValidationException(code("DCK-0413", 400), "x");
        })
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DCK-0413");
    }

    @Test
    void shouldCarryCodesWhenSubclassesBuilt() {
        assertThat(new NotFoundException(code("DCK-0404", 404), "x").getHttpStatus()).isEqualTo(404);
        assertThat(new UpstreamException("card service failed").getErrorCode())
                .isEqualTo(CommonErrorCodes.UPSTREAM_FAILURE);
        IllegalStateException cause = new IllegalStateException("boom");
        assertThat(new UpstreamException(CommonErrorCodes.UPSTREAM_FAILURE, "x", cause).getCause()).isSameAs(cause);
    }

    private static ErrorCode code(String value, int status) {
        return new ErrorCode() {
            @Override
            public String code() {
                return value;
            }

            @Override
            public int httpStatus() {
                return status;
            }

            @Override
            public String userMessage() {
                return "user message";
            }
        };
    }
}
