package com.company.sdk.core;

import java.util.Objects;

/** Stable, machine-readable error identifier plus its default user-facing message. Modules implement it with enums. */
public interface ErrorCode {

    /** Stable identifier returned to API consumers, e.g. {@code HTTP_TIMEOUT}. */
    String code();

    /** Safe, user-facing message used when the caller does not supply one. */
    String defaultMessage();

    ErrorType type();

    /** Ad-hoc code for application errors that do not warrant an enum. */
    static ErrorCode of(ErrorType type, String code, String defaultMessage) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(defaultMessage, "defaultMessage");
        return new ErrorCode() {
            @Override
            public String code() {
                return code;
            }

            @Override
            public String defaultMessage() {
                return defaultMessage;
            }

            @Override
            public ErrorType type() {
                return type;
            }

            @Override
            public String toString() {
                return code;
            }
        };
    }
}
