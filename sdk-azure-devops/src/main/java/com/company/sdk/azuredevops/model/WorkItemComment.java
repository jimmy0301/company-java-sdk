package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/** A comment on a work item (text is HTML). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorkItemComment(Integer id, Integer workItemId, String text, Identity createdBy, OffsetDateTime createdDate, OffsetDateTime modifiedDate) {}
