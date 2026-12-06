package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/** One push (iteration) of a pull request. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PullRequestIteration(Integer id, OffsetDateTime createdDate, CommitRef sourceRefCommit, CommitRef targetRefCommit, CommitRef commonRefCommit) {}
