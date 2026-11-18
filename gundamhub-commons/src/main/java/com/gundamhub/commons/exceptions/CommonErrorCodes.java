package com.gundamhub.commons.exceptions;

/** Error codes shared by every service, under the {@code GEN} domain. */
public enum CommonErrorCodes implements ErrorCode {

    MALFORMED_REQUEST("GEN-0401", 400, "The request could not be read."),
    MISSING_REQUEST_VALUE("GEN-0402", 400, "The request is missing a required value."),
    VALIDATION_FAILED("GEN-0403", 422, "Some of the values you sent aren't valid."),
    NOT_FOUND("GEN-0404", 404, "We couldn't find what you were looking for."),
    REQUEST_REJECTED("GEN-0405", 400, "The request was rejected."),
    INTERNAL_ERROR("GEN-0501", 500, "Something went wrong on our side. Please try again."),
    DEPENDENCY_UNAVAILABLE("GEN-0502", 503, "A service we depend on is unavailable. Please try again shortly."),
    DEPENDENCY_TIMEOUT("GEN-0503", 503, "A service we depend on took too long to respond. Please try again."),
    UPSTREAM_FAILURE("GEN-0504", 502, "A service we depend on returned an error.");

    private final String code;
    private final int httpStatus;
    private final String userMessage;

    CommonErrorCodes(String code, int httpStatus, String userMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.userMessage = userMessage;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }

    @Override
    public String userMessage() {
        return userMessage;
    }
}
