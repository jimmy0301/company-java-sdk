package com.company.sdk.azuredevops.model;

/**
 * A changed file. {@code originalPath} is set for renames; {@code beforeCommit} and {@code afterCommit} are the
 * commits the two versions are read from.
 */
public record FileChange(String path, String originalPath, String changeType, String beforeCommit, String afterCommit) {

    public boolean isAdded() {
        return changeType != null && changeType.contains("add");
    }

    public boolean isDeleted() {
        return changeType != null && changeType.contains("delete");
    }

    /** Path of the file in the "before" version (differs from {@link #path()} for renames). */
    public String beforePath() {
        return originalPath != null ? originalPath : path;
    }
}
