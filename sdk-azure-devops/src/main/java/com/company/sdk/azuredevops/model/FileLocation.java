package com.company.sdk.azuredevops.model;

/** Anchor for a new PR comment on a file. {@code rightSide} true = the new version, false = the old version. */
public record FileLocation(String path, int line, boolean rightSide) {}
