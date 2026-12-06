package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Git repository. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Repository(String id, String name, String defaultBranch, String webUrl, String remoteUrl, ProjectRef project) {}
