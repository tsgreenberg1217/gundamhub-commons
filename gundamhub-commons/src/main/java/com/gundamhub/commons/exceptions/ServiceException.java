package com.gundamhub.commons.exceptions;

import com.gundamhub.commons.models.ErrorDetail;
import java.util.Objects;

/**
 * Base class for every exception a GundamHub service throws on purpose. Unchecked, and carries the
 * {@link ErrorCode} that decides the HTTP status and the error body.
 */
public class ServiceException extends RuntimeException {

    private final transient ErrorCode errorCode;

    /** Creates an exception with a technical message for logs and developers. */
    public ServiceException(ErrorCode errorCode, String message) {
        this(errorCode, message, null);
    }

    /** Creates an exception that wraps a cause. */
    public ServiceException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
    }

    /** The HTTP status to return. */
    public int getHttpStatus() {
        return errorCode.httpStatus();
    }

    /** The error code. */
    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /** The {@code error} object for the response envelope. */
    public ErrorDetail toError() {
        return new ErrorDetail(errorCode.code(), getMessage(), errorCode.userMessage(), System.currentTimeMillis());
    }
}
