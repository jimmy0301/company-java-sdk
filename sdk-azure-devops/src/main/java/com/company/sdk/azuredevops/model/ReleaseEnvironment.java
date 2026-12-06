package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A stage of a release and its deployment status. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReleaseEnvironment(Integer id, String name, String status) {}
