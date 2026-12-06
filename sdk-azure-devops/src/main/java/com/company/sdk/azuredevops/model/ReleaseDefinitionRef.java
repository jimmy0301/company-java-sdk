package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Release pipeline definition. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReleaseDefinitionRef(Integer id, String name, String path) {}
