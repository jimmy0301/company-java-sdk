package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Line and column in a file (1-based). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FilePosition(Integer line, Integer offset) {}
