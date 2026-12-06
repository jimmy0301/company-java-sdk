package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A user as returned by Azure DevOps. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Identity(String id, String displayName, String uniqueName) {}
