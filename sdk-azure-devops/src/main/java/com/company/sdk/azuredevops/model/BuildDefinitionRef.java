package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Build (pipeline) definition reference. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BuildDefinitionRef(Integer id, String name, String path) {}
