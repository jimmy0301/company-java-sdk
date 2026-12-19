package com.company.sdk.web;

import com.company.sdk.core.SdkException;

/** Decides which HTTP status our API returns for an {@link SdkException}. Define a bean of this type to override. */
@FunctionalInterface
public interface ExceptionStatusMapper {

    int resolve(SdkException exception);
}
