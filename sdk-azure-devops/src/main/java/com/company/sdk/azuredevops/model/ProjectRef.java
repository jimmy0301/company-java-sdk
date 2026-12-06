package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Project reference. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectRef(String id, String name) {}
