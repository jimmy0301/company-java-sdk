package com.company.sdk.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.sdk.core.ApiException;
import com.company.sdk.core.ConflictException;
import com.company.sdk.core.ErrorCode;
import com.company.sdk.core.ErrorType;
import com.company.sdk.core.ForbiddenException;
import com.company.sdk.core.OutboundException;
import com.company.sdk.core.ResourceNotFoundException;
import com.company.sdk.core.UnauthorizedException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class ExceptionHandlingTest {

    static final ErrorCode UP = ErrorCode.of(ErrorType.UPSTREAM_ERROR, "DOWN_FAILED", "Downstream failed");
    static final ErrorCode UNAVAILABLE = ErrorCode.of(ErrorType.SERVICE_UNAVAILABLE, "POOL", "Pool exhausted");
    static final ErrorCode TIMEOUT = ErrorCode.of(ErrorType.UPSTREAM_TIMEOUT, "TIMEOUT", "Timed out");

    static class Down extends OutboundException {
        Down(ErrorCode code, Integer downstream) {
            super(code, "GET http://internal/x returned HTTP " + downstream + " body=SECRET", null, downstream, null);
        }
    }

    record Body(@NotBlank(message = "must not be blank") String name) {}

    @RestController
    static class TestController {
        @GetMapping("/down/{status}")
        String down(@PathVariable int status) {
            throw new Down(UP, status);
        }

        @GetMapping("/nodownstream/{kind}")
        String noDownstream(@PathVariable String kind) {
            throw new Down(kind.equals("pool") ? UNAVAILABLE : kind.equals("timeout") ? TIMEOUT : UP, null);
        }

        @GetMapping("/api/{kind}")
        String api(@PathVariable String kind) {
            throw switch (kind) {
                case "bad" -> new ApiException(ErrorType.INVALID_REQUEST, "BAD_ID", "Sample ID is required");
                case "401" -> new UnauthorizedException();
                case "403" -> new ForbiddenException();
                case "404" -> new ResourceNotFoundException("SAMPLE_NOT_FOUND", "Sample not found");
                default -> new ConflictException();
            };
        }

        @GetMapping("/boom")
        String boom() {
            throw new IllegalStateException("db password is hunter2");
        }

        @GetMapping("/illegal")
        String illegal() {
            throw new IllegalArgumentException("not a client error");
        }

        @PostMapping("/valid")
        String valid(@Valid @RequestBody Body body) {
            return body.name();
        }
    }

    private final MockMvc mvc = build(new DefaultExceptionStatusMapper());

    private static MockMvc build(ExceptionStatusMapper mapper) {
        return MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(mapper, "traceId"))
                .build();
    }

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void downstreamStatusMapping() throws Exception {
        mvc.perform(get("/down/503")).andExpect(status().is(503));
        mvc.perform(get("/down/504")).andExpect(status().is(504));
        mvc.perform(get("/down/502")).andExpect(status().is(502));
        for (String s : new String[] {"401", "403", "404", "500", "429"}) {
            mvc.perform(get("/down/" + s)).andExpect(status().is(502));
        }
    }

    @Test
    void outboundWithoutDownstreamStatusUsesErrorType() throws Exception {
        mvc.perform(get("/nodownstream/pool")).andExpect(status().is(503));
        mvc.perform(get("/nodownstream/timeout")).andExpect(status().is(504));
        mvc.perform(get("/nodownstream/other")).andExpect(status().is(502));
    }

    @Test
    void responseOnlyContainsUserMessage() throws Exception {
        String json = mvc.perform(get("/down/401"))
                .andExpect(status().is(502))
                .andExpect(jsonPath("$.code").value("DOWN_FAILED"))
                .andExpect(jsonPath("$.message").value("Downstream failed"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(jsonPath("$.traceId").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(json).doesNotContain("SECRET").doesNotContain("internal");
    }

    @Test
    void apiExceptionsMapToClientStatuses() throws Exception {
        mvc.perform(get("/api/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_ID"))
                .andExpect(jsonPath("$.message").value("Sample ID is required"));
        mvc.perform(get("/api/401")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/403")).andExpect(status().isForbidden());
        mvc.perform(get("/api/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SAMPLE_NOT_FOUND"));
        mvc.perform(get("/api/409")).andExpect(status().isConflict());
    }

    @Test
    void unexpectedExceptionsAreGenericAndIllegalArgumentIsNot400() throws Exception {
        String json = mvc.perform(get("/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(json).doesNotContain("hunter2");
        mvc.perform(get("/illegal")).andExpect(status().isInternalServerError());
    }

    @Test
    void validationErrorsListFields() throws Exception {
        mvc.perform(post("/valid").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("name"))
                .andExpect(jsonPath("$.details[0].message").value("must not be blank"));
    }

    @Test
    void malformedBodyAndSpringErrors() throws Exception {
        mvc.perform(post("/valid").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST_BODY"));
        mvc.perform(post("/boom")).andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void traceIdComesFromMdc() throws Exception {
        MDC.put("traceId", "abc123");
        mvc.perform(get("/api/404")).andExpect(jsonPath("$.traceId").value("abc123"));
    }

    @Test
    void customMapperOverridesStatus() throws Exception {
        MockMvc custom = build(e -> 418);
        custom.perform(get("/api/404")).andExpect(status().is(418));
    }

    static class ExtendedHandler extends GlobalExceptionHandler {
        ExtendedHandler() {
            super(new DefaultExceptionStatusMapper(), "traceId");
        }

        @org.springframework.web.bind.annotation.ExceptionHandler(UnsupportedOperationException.class)
        public org.springframework.http.ResponseEntity<com.company.sdk.core.ErrorResponse> handleUnsupported(
                UnsupportedOperationException e) {
            return respond(501, "NOT_IMPLEMENTED", "Not implemented", null);
        }
    }

    @RestController
    static class UnsupportedController {
        @GetMapping("/unsupported")
        String unsupported() {
            throw new UnsupportedOperationException("internal detail");
        }
    }

    @Test
    void subclassCanReuseRespondAndKeepsTraceIdAndBuiltInHandlers() throws Exception {
        MockMvc ext = MockMvcBuilders.standaloneSetup(new UnsupportedController(), new TestController())
                .setControllerAdvice(new ExtendedHandler())
                .build();
        MDC.put("traceId", "t-1");
        ext.perform(get("/unsupported"))
                .andExpect(status().is(501))
                .andExpect(jsonPath("$.code").value("NOT_IMPLEMENTED"))
                .andExpect(jsonPath("$.traceId").value("t-1"));
        ext.perform(get("/api/404")).andExpect(status().isNotFound());
    }
}
