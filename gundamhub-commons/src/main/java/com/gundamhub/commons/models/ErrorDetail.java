package com.gundamhub.commons.models;

/**
 * The single {@code error} object inside a {@link ResponseBody}.
 *
 * @param errorCode   code in {@code DOMAIN-SSEE} form, e.g. {@code DCK-0411}
 * @param message     technical description for logs and developers; never contains secrets or stack traces
 * @param userMessage text safe to show to an end user
 * @param time        epoch milliseconds when the error was created
 */
public record ErrorDetail(String errorCode, String message, String userMessage, long time) {
}
