package com.company.sdk.azuredevops.model;

import java.nio.charset.StandardCharsets;

/** Both versions of a changed file. {@code before} is null for added files, {@code after} for deleted ones. */
public record FileVersions(FileChange change, byte[] before, byte[] after) {

    public String beforeText() {
        return before == null ? null : new String(before, StandardCharsets.UTF_8);
    }

    public String afterText() {
        return after == null ? null : new String(after, StandardCharsets.UTF_8);
    }
}
