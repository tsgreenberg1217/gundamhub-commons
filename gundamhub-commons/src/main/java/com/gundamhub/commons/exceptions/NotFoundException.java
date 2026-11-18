package com.gundamhub.commons.exceptions;

/** A requested resource doesn't exist. Returned as HTTP 404. */
public class NotFoundException extends ServiceException {

    /** A not-found error with the generic {@code GEN-0404} code. */
    public NotFoundException(String message) {
        super(CommonErrorCodes.NOT_FOUND, message);
    }

    /** A not-found error with a domain code. */
    public NotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
