package com.company.sdk.azuredevops;

import com.company.sdk.core.OutboundException;
import com.company.sdk.http.HttpStatusException;

/**
 * Azure DevOps answered with a non-2xx status. Azure's own error text is available through {@link #upstreamMessage()}
 * and {@link #upstreamType()} for logs and diagnosis; it is not part of {@link #userMessage()}.
 */
public class AzureDevOpsException extends OutboundException {

    private final String upstreamMessage;
    private final String upstreamType;

    AzureDevOpsException(HttpStatusException cause, AzureDevOpsError error) {
        super(
                AzureDevOpsErrorCode.forStatus(cause.statusCode()),
                "Azure DevOps returned HTTP " + cause.statusCode() + (error.message() == null ? "" : ": " + error.message()),
                null,
                cause.statusCode(),
                cause);
        this.upstreamMessage = error.message();
        this.upstreamType = error.typeKey() != null ? error.typeKey() : error.typeName();
    }

    /** Message in Azure's error body, or {@code null}. Never return it to API consumers. */
    public String upstreamMessage() {
        return upstreamMessage;
    }

    /** Azure's {@code typeKey} (or {@code typeName}) from the error body, or {@code null}. */
    public String upstreamType() {
        return upstreamType;
    }
}
