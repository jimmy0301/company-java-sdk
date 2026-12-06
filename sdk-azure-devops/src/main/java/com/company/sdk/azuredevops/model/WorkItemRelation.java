package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Link from a work item (e.g. ArtifactLink to a PR, Hierarchy-Forward to a child). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorkItemRelation(String rel, String url) {}
