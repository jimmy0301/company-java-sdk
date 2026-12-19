package com.company.sdk.web;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class FiltersTest {

    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLoggingFilter.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @BeforeEach
    void attach() {
        logger.setLevel(Level.DEBUG);
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detach() {
        logger.detachAppender(appender);
        MDC.clear();
    }

    private List<String> logs() {
        List<String> out = new ArrayList<>();
        appender.list.forEach(e -> out.add(e.getLevel() + " " + e.getFormattedMessage()));
        return out;
    }

    private MockHttpServletRequest post(String uri, String body) {
        MockHttpServletRequest r = new MockHttpServletRequest("POST", uri);
        r.setContentType("application/json");
        r.setCharacterEncoding("UTF-8");
        r.setContent(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return r;
    }

    // --- TraceIdFilter ---

    @Test
    void traceIdUsesSafeHeaderValueAndCleansUp() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/x");
        req.addHeader("X-Trace-Id", "abc-123");
        MockHttpServletResponse res = new MockHttpServletResponse();
        String[] seen = new String[1];
        new TraceIdFilter("traceId", "X-Trace-Id")
                .doFilter(req, res, new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
                    @Override
                    protected void service(jakarta.servlet.http.HttpServletRequest q, jakarta.servlet.http.HttpServletResponse s) {
                        seen[0] = MDC.get("traceId");
                    }
                }));
        assertThat(seen[0]).isEqualTo("abc-123");
        assertThat(res.getHeader("X-Trace-Id")).isEqualTo("abc-123");
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    void traceIdGeneratedWhenHeaderMissingOrUnsafe() throws Exception {
        for (String bad : new String[] {null, "bad id\r\nX: y", "x".repeat(65)}) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/x");
            if (bad != null) {
                req.addHeader("X-Trace-Id", bad);
            }
            MockHttpServletResponse res = new MockHttpServletResponse();
            new TraceIdFilter("traceId", "X-Trace-Id").doFilter(req, res, new MockFilterChain());
            assertThat(res.getHeader("X-Trace-Id")).matches("[0-9a-f-]{36}");
        }
    }

    @Test
    void traceIdKeepsValueAlreadyInMdc() throws Exception {
        MDC.put("traceId", "from-tracing");
        MockHttpServletResponse res = new MockHttpServletResponse();
        new TraceIdFilter("traceId", "X-Trace-Id").doFilter(new MockHttpServletRequest("GET", "/x"), res, new MockFilterChain());
        assertThat(res.getHeader("X-Trace-Id")).isEqualTo("from-tracing");
        assertThat(MDC.get("traceId")).isEqualTo("from-tracing");
    }

    // --- RequestLoggingFilter ---

    @Test
    void logsSummaryWithoutQueryString() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/samples/1");
        req.setQueryString("token=SECRET");
        MockHttpServletResponse res = new MockHttpServletResponse();
        res.setStatus(404);
        new RequestLoggingFilter(false, 100, List.of(), List.of()).doFilter(req, res, new MockFilterChain());
        assertThat(logs()).hasSize(1);
        assertThat(logs().get(0)).matches("INFO GET /samples/1 -> 404 \\(\\d+ ms\\)");
        assertThat(logs().toString()).doesNotContain("SECRET");
    }

    @Test
    void bodyIsOffByDefaultAndMaskedWhenOn() throws Exception {
        var handler = new jakarta.servlet.http.HttpServlet() {
            @Override
            protected void doPost(jakarta.servlet.http.HttpServletRequest q, jakarta.servlet.http.HttpServletResponse s)
                    throws java.io.IOException {
                q.getInputStream().readAllBytes();
            }
        };
        new RequestLoggingFilter(false, 100, List.of(), List.of())
                .doFilter(post("/login", "{\"password\":\"p\"}"), new MockHttpServletResponse(), new MockFilterChain(handler));
        assertThat(logs()).noneMatch(l -> l.contains("request body"));

        appender.list.clear();
        new RequestLoggingFilter(true, 100, List.of("idNumber"), List.of())
                .doFilter(post("/login", "{\"user\":\"bob\",\"password\":\"p\",\"idNumber\":\"A1\"}"),
                        new MockHttpServletResponse(), new MockFilterChain(handler));
        String all = String.join("\n", logs());
        assertThat(all).contains("request body: {\"user\":\"bob\",\"password\":\"***\",\"idNumber\":\"***\"}");
        assertThat(all).doesNotContain("A1").doesNotContain("\"p\"");
    }

    @Test
    void excludedPathsAreNotLogged() throws Exception {
        new RequestLoggingFilter(false, 100, List.of(), List.of("/actuator/**"))
                .doFilter(new MockHttpServletRequest("GET", "/actuator/health"), new MockHttpServletResponse(), new MockFilterChain());
        assertThat(logs()).isEmpty();
    }

    @Test
    void exceptionFromChainIsLoggedAs500AndRethrown() {
        var boom = new jakarta.servlet.http.HttpServlet() {
            @Override
            protected void service(jakarta.servlet.http.HttpServletRequest q, jakarta.servlet.http.HttpServletResponse s) {
                throw new IllegalStateException("x");
            }
        };
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                new RequestLoggingFilter(false, 100, List.of(), List.of())
                        .doFilter(new MockHttpServletRequest("GET", "/b"), new MockHttpServletResponse(), new MockFilterChain(boom)));
        assertThat(logs().get(0)).startsWith("INFO GET /b -> 500");
    }
}
