package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Where a PR thread is anchored; null for general threads. Right = new version, left = old. */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ThreadContext(String filePath, FilePosition rightFileStart, FilePosition rightFileEnd, FilePosition leftFileStart, FilePosition leftFileEnd) {}
