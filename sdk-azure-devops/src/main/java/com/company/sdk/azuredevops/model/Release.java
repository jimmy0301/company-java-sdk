package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.List;

/** A release; list responses may omit environments. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Release(Integer id, String name, String status, OffsetDateTime createdOn, String description, ReleaseDefinitionRef releaseDefinition, Identity createdBy, List<ReleaseEnvironment> environments) {}
