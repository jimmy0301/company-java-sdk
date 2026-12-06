package com.company.sdk.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.company.sdk.core.Result;
import org.junit.jupiter.api.Test;

class GlobalExceptionHandlerTest {

    @Test
    void badRequestMapsToFailResult() {
        Result<Void> r = new GlobalExceptionHandler().handleBadRequest(new IllegalArgumentException("bad"));
        assertFalse(r.success());
        assertEquals("bad", r.message());
    }
}
