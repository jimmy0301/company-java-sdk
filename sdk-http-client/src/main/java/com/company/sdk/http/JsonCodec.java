package com.company.sdk.http;

/** Pluggable JSON (de)serialization so the client does not hard-code a library. */
public interface JsonCodec {

    String toJson(Object value);

    <T> T fromJson(String json, Class<T> type);
}
