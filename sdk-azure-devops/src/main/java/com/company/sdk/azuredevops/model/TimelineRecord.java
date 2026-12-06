package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A stage/job/task of a build; log may be null. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TimelineRecord(String id, String parentId, String type, String name, String state, String result, Integer order, LogRef log) {}
