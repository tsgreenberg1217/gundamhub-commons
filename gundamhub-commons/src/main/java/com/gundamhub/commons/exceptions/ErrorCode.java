package com.gundamhub.commons.exceptions;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An error code in {@code DOMAIN-SSEE} form.
 *
 * <ul>
 *   <li>{@code DOMAIN}: three upper-case letters naming the owning domain (GEN, AIM, CRD, DCK).</li>
 *   <li>{@code SS}: the HTTP status class, {@code 04} for 4xx or {@code 05} for 5xx.</li>
 *   <li>{@code EE}: a sequence number within that domain and class.</li>
 * </ul>
 *
 * <p>Each service declares its codes in an {@code ErrorCodes} enum implementing this interface. The full
 * catalog lives in {@code docs/contracts/errors.md} in the parent repository.
 */
public interface ErrorCode {

    /** The {@code DOMAIN-SSEE} format. */
    Pattern FORMAT = Pattern.compile("^[A-Z]{3}-0([45])\\d{2}$");

    /** The code string, e.g. {@code DCK-0411}. */
    String code();

    /** The HTTP status returned for this error. */
    int httpStatus();

    /** A message safe to show to an end user. */
    String userMessage();

    /** True when the code matches {@code DOMAIN-SSEE} and its status class matches {@link #httpStatus()}. */
    default boolean isWellFormed() {
        Matcher matcher = FORMAT.matcher(code());
        return matcher.matches() && Integer.parseInt(matcher.group(1)) == httpStatus() / 100;
    }
}
