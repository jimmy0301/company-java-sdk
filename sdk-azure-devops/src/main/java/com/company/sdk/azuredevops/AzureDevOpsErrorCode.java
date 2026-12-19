package com.company.sdk.azuredevops;

import com.company.sdk.core.ErrorCode;
import com.company.sdk.core.ErrorType;

/** Error codes raised by the Azure DevOps client. */
public enum AzureDevOpsErrorCode implements ErrorCode {
    ADO_NOT_FOUND("Azure DevOps resource was not found"),
    ADO_AUTH_FAILED("Azure DevOps rejected the credentials or the access is denied"),
    ADO_RATE_LIMITED("Azure DevOps rate limit exceeded"),
    ADO_REQUEST_FAILED("Azure DevOps request failed");

    private final String defaultMessage;

    AzureDevOpsErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }

    @Override
    public ErrorType type() {
        return ErrorType.UPSTREAM_ERROR;
    }

    static AzureDevOpsErrorCode forStatus(int status) {
        return switch (status) {
            case 404 -> ADO_NOT_FOUND;
            case 401, 403 -> ADO_AUTH_FAILED;
            case 429 -> ADO_RATE_LIMITED;
            default -> ADO_REQUEST_FAILED;
        };
    }
}
