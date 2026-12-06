package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** PR reviewer; vote: 10 approved, 5 approved with suggestions, 0 none, -5 waiting, -10 rejected. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Reviewer(String id, String displayName, String uniqueName, Integer vote) {}
