package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Commit reference. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CommitRef(String commitId) {}
