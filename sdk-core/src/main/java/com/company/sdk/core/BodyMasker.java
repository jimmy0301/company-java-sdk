package com.company.sdk.core;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Masks the values of sensitive fields in JSON or form-encoded text before it is logged. Matching is by field name
 * only (case-insensitive, whole name): other sensitive data in a body is not detected.
 */
public final class BodyMasker {

    private static final String BUILT_IN =
            "password|passwd|pwd|secret|client_?secret|token|access_?token|refresh_?token|id_?token|api_?key|apikey|authorization|pat|credentials?";

    private final Pattern jsonField;
    private final Pattern formField;

    /** Built-in names only (password, token, secret, api key, authorization...). */
    public BodyMasker() {
        this(List.of());
    }

    /** @param extraFields names to mask in addition to the built-in ones, e.g. {@code List.of("idNumber")} */
    public BodyMasker(List<String> extraFields) {
        StringBuilder names = new StringBuilder(BUILT_IN);
        if (extraFields != null) {
            for (String f : extraFields) {
                if (f != null && !f.isBlank()) {
                    names.append('|').append(Pattern.quote(f.strip()));
                }
            }
        }
        this.jsonField = Pattern.compile(
                "(\"(?:" + names + ")\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"", Pattern.CASE_INSENSITIVE);
        this.formField = Pattern.compile("((?:^|&)(?:" + names + ")=)[^&]*", Pattern.CASE_INSENSITIVE);
    }

    public String mask(String text) {
        String r = jsonField.matcher(text).replaceAll("$1\"***\"");
        return formField.matcher(r).replaceAll("$1***");
    }

    /** True for content types worth logging as text: JSON, XML, text/*, form-encoded. */
    public static boolean isTextual(String contentType) {
        if (contentType == null) {
            return false;
        }
        String v = contentType.toLowerCase(java.util.Locale.ROOT);
        return v.contains("json") || v.contains("xml") || v.startsWith("text/") || v.contains("x-www-form-urlencoded");
    }
}
