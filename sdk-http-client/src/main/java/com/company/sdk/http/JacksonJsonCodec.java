package com.company.sdk.http;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** {@link JsonCodec} backed by Jackson 3 ({@code tools.jackson}), the version Spring Boot 4 uses. */
public class JacksonJsonCodec implements JsonCodec {

    private final ObjectMapper mapper;

    public JacksonJsonCodec() {
        this(JsonMapper.builder().findAndAddModules().build());
    }

    public JacksonJsonCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new HttpRequestException(
                    HttpErrorCode.HTTP_REQUEST_SERIALIZATION_FAILED,
                    "Failed to serialize " + value.getClass().getName() + " to JSON",
                    e);
        }
    }

    @Override
    public <T> T fromJson(String json, Class<T> type) {
        try {
            return mapper.readValue(json, type);
        } catch (JacksonException e) {
            throw new HttpResponseException("Failed to deserialize response into " + type.getName(), e);
        }
    }
}
