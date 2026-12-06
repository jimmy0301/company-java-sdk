package com.company.sdk.azuredevops.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/** A PR comment. commentType: text, codeChange or system (automatic events). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ThreadComment(Integer id, Integer parentCommentId, Identity author, String content, OffsetDateTime publishedDate, String commentType) {
    public boolean isSystem() {
        return "system".equalsIgnoreCase(commentType);
    }
}
