package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Old and new value of one field in a work item update. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FieldChange(Object oldValue, Object newValue) {}
