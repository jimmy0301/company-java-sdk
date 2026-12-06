package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** Build timeline. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Timeline(String id, List<TimelineRecord> records) {}
