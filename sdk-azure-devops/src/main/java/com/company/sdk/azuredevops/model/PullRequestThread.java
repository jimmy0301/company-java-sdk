package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.List;

/** A PR comment thread. status: active, fixed, wontFix, closed, byDesign, pending. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PullRequestThread(Integer id, String status, List<ThreadComment> comments, ThreadContext threadContext, Boolean isDeleted, OffsetDateTime lastUpdatedDate) {}
