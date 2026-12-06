package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

/** A work item. Fields are keyed by reference name such as System.Title. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorkItem(Integer id, Integer rev, Map<String, Object> fields, List<WorkItemRelation> relations, String url) {
    /** Raw field value, or null. Identity fields (e.g. System.AssignedTo) are maps; use the typed helpers for text. */
    public Object field(String referenceName) {
        return fields == null ? null : fields.get(referenceName);
    }

    /** Field as text; identity fields give the display name. */
    public String text(String referenceName) {
        Object v = field(referenceName);
        if (v instanceof Map<?, ?> m) {
            Object name = m.get("displayName");
            return name == null ? null : name.toString();
        }
        return v == null ? null : v.toString();
    }

    public String title() {
        return text("System.Title");
    }

    public String type() {
        return text("System.WorkItemType");
    }

    public String state() {
        return text("System.State");
    }

    public String assignedTo() {
        return text("System.AssignedTo");
    }
}
