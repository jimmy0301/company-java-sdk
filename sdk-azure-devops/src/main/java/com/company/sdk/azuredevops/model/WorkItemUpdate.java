package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.Map;

/** One revision of a work item and the fields it changed (history). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorkItemUpdate(Integer id, Integer workItemId, Integer rev, Identity revisedBy, OffsetDateTime revisedDate, Map<String, FieldChange> fields) {}
