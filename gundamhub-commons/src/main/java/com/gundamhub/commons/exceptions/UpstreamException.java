package com.gundamhub.commons.exceptions;

/**
 * An upstream service answered with an error. Facades throw this after unwrapping the upstream's envelope,
 * so the upstream's response is never passed through to our own callers.
 */
public class UpstreamException extends ServiceException {

    /** An upstream failure with the generic {@code GEN-0504} code. */
    public UpstreamException(String message) {
        super(CommonErrorCodes.UPSTREAM_FAILURE, message);
    }

    /** An upstream failure with a domain code, keeping the cause. */
    public UpstreamException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
