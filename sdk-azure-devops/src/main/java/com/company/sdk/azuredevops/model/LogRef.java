package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Reference to a build log. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LogRef(Integer id) {}
