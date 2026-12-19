package com.company.sdk.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApacheHttpClientTest {

    private HttpServer server;
    private final AtomicInteger hits = new AtomicInteger();
    private final List<String> events = new ArrayList<>();
    private ApacheHttpClient client;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/echo", ex -> {
            byte[] in = ex.getRequestBody().readAllBytes();
            String out = ex.getRequestMethod() + "|" + ex.getRequestURI().getRawQuery() + "|"
                    + ex.getRequestHeaders().getFirst("X-Test") + "|" + new String(in, StandardCharsets.UTF_8);
            reply(ex, 200, out);
        });
        server.createContext("/flaky", ex -> reply(ex, hits.incrementAndGet() < 3 ? 503 : 200, "ok"));
        server.createContext("/always503", ex -> {
            hits.incrementAndGet();
            reply(ex, 503, "down");
        });
        server.createContext("/error", ex -> reply(ex, 422, "{\"code\":\"E42\"}"));
        server.createContext("/slow", ex -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            reply(ex, 200, "late");
        });
        server.createContext("/json", ex -> reply(ex, 200, "{\"name\":\"x\"}"));
        server.start();
        client = new ApacheHttpClient(HttpClientConfig.defaults(), List.of(new HttpInterceptor() {
            @Override
            public HttpRequest beforeRequest(HttpRequest request) {
                events.add("before");
                return request.withHeader("X-Test", "from-interceptor");
            }

            @Override
            public void afterResponse(HttpRequest request, HttpResponse<byte[]> response, long ms) {
                events.add("after:" + response.statusCode());
            }

            @Override
            public void onError(HttpRequest request, RuntimeException error, long ms) {
                events.add("error");
            }
        }));
    }

    @AfterEach
    void stop() {
        client.close();
        server.stop(0);
    }

    private String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    private static void reply(HttpExchange ex, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }

    private ApacheHttpClient withRetries(int n) {
        return new ApacheHttpClient(HttpClientConfig.defaults().withRetries(n, Duration.ofMillis(10)), List.of());
    }

    @Test
    void postSendsBodyHeaderAndMultiValueQuery() {
        HttpResponse<String> r = client.execute(HttpRequest.post(url("/echo"))
                .query("a", "1")
                .query("a", "2")
                .header("X-Test", "h")
                .body("hello")
                .build(), String.class);
        assertThat(r.statusCode()).isEqualTo(200);
        // interceptor header is added on top of the caller's header
        assertThat(r.body()).startsWith("POST|a=1&a=2|").endsWith("|hello");
    }

    @Test
    void allMethodsWork() {
        assertThat(client.get(url("/echo"), String.class).body()).startsWith("GET|");
        assertThat(client.put(url("/echo"), "b", String.class).body()).startsWith("PUT|");
        assertThat(client.patch(url("/echo"), "b", String.class).body()).startsWith("PATCH|");
        assertThat(client.delete(url("/echo")).statusCode()).isEqualTo(200);
    }

    @Test
    void non2xxThrowsStatusExceptionWithBody() {
        assertThatThrownBy(() -> client.get(url("/error"), String.class))
                .isInstanceOfSatisfying(HttpStatusException.class, e -> {
                    assertThat(e.statusCode()).isEqualTo(422);
                    assertThat(e.bodyAsString()).contains("E42");
                });
    }

    @Test
    void connectionFailureThrowsClientException() {
        server.stop(0);
        assertThatThrownBy(() -> client.get(url("/echo"), String.class))
                .isInstanceOf(HttpClientException.class)
                .isNotInstanceOf(HttpStatusException.class);
        assertThat(events).contains("error");
    }

    @Test
    void responseTimeoutThrowsTimeoutException() {
        HttpRequest req = HttpRequest.get(url("/slow"))
                .responseTimeout(Duration.ofMillis(100))
                .build();
        assertThatThrownBy(() -> client.execute(req, String.class)).isInstanceOf(HttpTimeoutException.class);
    }

    @Test
    void statusErrorCodesFollowDownstreamStatus() {
        assertThatThrownBy(() -> client.get(url("/always503"), String.class))
                .isInstanceOfSatisfying(HttpStatusException.class, e -> {
                    assertThat(e.errorCode().code()).isEqualTo("HTTP_SERVICE_UNAVAILABLE");
                    assertThat(e.downstreamStatusCode()).isEqualTo(503);
                    assertThat(e.userMessage()).isEqualTo("Downstream service is unavailable");
                });
        assertThatThrownBy(() -> client.get(url("/error"), String.class))
                .isInstanceOfSatisfying(HttpStatusException.class, e -> {
                    assertThat(e.errorCode().code()).isEqualTo("HTTP_STATUS_ERROR");
                    // downstream body stays out of both messages
                    assertThat(e.userMessage()).doesNotContain("E42");
                    assertThat(e.getMessage()).doesNotContain("E42");
                });
    }

    @Test
    void customErrorMessageReplacesUserMessageOnly() {
        assertThatThrownBy(() -> client.execute(HttpRequest.get(url("/always503")).build(), String.class, "Cannot load sample"))
                .isInstanceOfSatisfying(HttpStatusException.class, e -> {
                    assertThat(e.userMessage()).isEqualTo("Cannot load sample");
                    assertThat(e.errorCode().code()).isEqualTo("HTTP_SERVICE_UNAVAILABLE");
                    assertThat(e.statusCode()).isEqualTo(503);
                    assertThat(e.getMessage()).contains("returned HTTP 503");
                });
        HttpRequest slow = HttpRequest.get(url("/slow")).responseTimeout(Duration.ofMillis(100)).build();
        assertThatThrownBy(() -> client.execute(slow, String.class, "Too slow"))
                .isInstanceOfSatisfying(HttpTimeoutException.class, e -> {
                    assertThat(e.userMessage()).isEqualTo("Too slow");
                    assertThat(e.timeoutType()).isEqualTo(HttpTimeoutException.TimeoutType.RESPONSE);
                    assertThat(e.errorCode().code()).isEqualTo("HTTP_TIMEOUT");
                });
    }

    @Test
    void technicalMessageOmitsQueryString() {
        assertThatThrownBy(() -> client.execute(HttpRequest.get(url("/error")).query("key", "S3CRET").build(), String.class))
                .satisfies(e -> assertThat(e.getMessage()).contains("/error").doesNotContain("S3CRET").doesNotContain("key="));
    }

    @Test
    void connectionRefusedIsConnectionException() {
        server.stop(0);
        assertThatThrownBy(() -> client.get(url("/echo"), String.class))
                .isInstanceOfSatisfying(HttpConnectionException.class, e -> {
                    assertThat(e.errorCode().code()).isEqualTo("HTTP_CONNECTION_FAILED");
                    assertThat(e.downstreamStatusCode()).isNull();
                });
    }

    @Test
    void invalidJsonResponseIsResponseException() {
        assertThatThrownBy(() -> client.get(url("/echo"), java.util.Map.class))
                .isInstanceOfSatisfying(HttpResponseException.class,
                        e -> assertThat(e.errorCode().code()).isEqualTo("HTTP_RESPONSE_DESERIALIZATION_FAILED"));
    }

    @Test
    void retryIsOffByDefault() {
        assertThatThrownBy(() -> client.get(url("/always503"), String.class)).isInstanceOf(HttpStatusException.class);
        assertThat(hits.get()).isEqualTo(1);
    }

    @Test
    void getRetriesOn503WhenEnabled() {
        try (ApacheHttpClient c = withRetries(2)) {
            assertThat(c.get(url("/flaky"), String.class).statusCode()).isEqualTo(200);
        }
        assertThat(hits.get()).isEqualTo(3);
    }

    @Test
    void postIsNeverRetried() {
        try (ApacheHttpClient c = withRetries(2)) {
            assertThatThrownBy(() -> c.post(url("/always503"), "x", String.class)).isInstanceOf(HttpStatusException.class);
        }
        assertThat(hits.get()).isEqualTo(1);
    }

    @Test
    void interceptorSeesRequestAndResponse() {
        client.get(url("/echo"), String.class);
        assertThat(events).containsExactly("before", "after:200");
    }

    @Test
    void configBuilderStartsFromDefaultsAndOverridesOnlyWhatIsSet() {
        HttpClientConfig c = HttpClientConfig.builder()
                .responseTimeout(Duration.ofSeconds(30))
                .maxRetries(2)
                .build();
        HttpClientConfig d = HttpClientConfig.defaults();
        assertThat(c.responseTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(c.maxRetries()).isEqualTo(2);
        assertThat(c.connectTimeout()).isEqualTo(d.connectTimeout());
        assertThat(c.maxConnections()).isEqualTo(d.maxConnections());
        assertThat(c.toBuilder().maxRetries(0).build().maxRetries()).isZero();
        assertThatThrownBy(() -> HttpClientConfig.builder().maxConnections(0).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    record Dto(String name) {}

    @Test
    void dtoResponseAndJsonRequestBody() {
        assertThat(client.get(url("/json"), Dto.class).body().name()).isEqualTo("x");
        // echo returns the posted JSON body as text after the "|" separators
        String echoed = client.post(url("/echo"), new Dto("y"), String.class).body();
        assertThat(echoed).endsWith("|{\"name\":\"y\"}");
    }
}
