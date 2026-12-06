package com.company.sdk.azuredevops.model;

import java.util.List;

/** Files changed by a pull request in one iteration. */
public record PullRequestChanges(PullRequestIteration iteration, List<FileChange> files) {}
