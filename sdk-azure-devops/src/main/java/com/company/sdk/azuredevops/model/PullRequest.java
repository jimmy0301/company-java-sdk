package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.List;

/** Pull request summary. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PullRequest(Integer pullRequestId, String title, String description, String status, Identity createdBy, OffsetDateTime creationDate, String sourceRefName, String targetRefName, String mergeStatus, Boolean isDraft, Repository repository, CommitRef lastMergeSourceCommit, CommitRef lastMergeTargetCommit, List<Reviewer> reviewers) {}
