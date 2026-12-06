package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** File or folder in a repository. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GitItem(String objectId, String path, String commitId, Boolean isFolder) {}
