package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/** CI build. status: notStarted/inProgress/completed...; result: succeeded/failed/canceled/partiallySucceeded. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Build(Integer id, String buildNumber, String status, String result, OffsetDateTime queueTime, OffsetDateTime startTime, OffsetDateTime finishTime, String sourceBranch, String sourceVersion, String reason, BuildDefinitionRef definition, Identity requestedFor, ProjectRef project) {}
