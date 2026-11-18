package com.gundamhub.commons.exceptions;

/** Invalid input from the caller. Always returned as HTTP 422. */
public class ValidationException extends ServiceException {

    private static final int UNPROCESSABLE = 422;

    /** A validation failure with the generic {@code GEN-0403} code. */
    public ValidationException(String message) {
        super(CommonErrorCodes.VALIDATION_FAILED, message);
    }

    /** A validation failure with a domain code, which must map to 422. */
    public ValidationException(ErrorCode errorCode, String message) {
        super(requireUnprocessable(errorCode), message);
    }

    private static ErrorCode requireUnprocessable(ErrorCode errorCode) {
        if (errorCode.httpStatus() != UNPROCESSABLE) {
            throw new IllegalArgumentException(
                    "Validation error codes must use HTTP 422, but " + errorCode.code() + " uses "
                            + errorCode.httpStatus());
        }
        return errorCode;
    }
}
