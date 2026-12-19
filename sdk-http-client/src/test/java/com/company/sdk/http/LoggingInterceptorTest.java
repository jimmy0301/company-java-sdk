package com.company.sdk.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LoggingInterceptorTest {

    private static final LoggingInterceptor DEFAULT = new LoggingInterceptor();

    @Test
    void masksSensitiveJsonFields() {
        String out = DEFAULT.redact("{\"user\":\"bob\",\"Password\":\"p@ss \\\"x\\\"\",\"apiKey\": \"k1\"}");
        assertThat(out).contains("\"user\":\"bob\"").contains("\"Password\":\"***\"").contains("\"apiKey\": \"***\"");
        assertThat(out).doesNotContain("p@ss").doesNotContain("k1");
    }

    @Test
    void masksSensitiveFormFields() {
        assertThat(DEFAULT.redact("a=1&token=abc&password=x%20y&b=2")).isEqualTo("a=1&token=***&password=***&b=2");
    }

    @Test
    void masksExtraFieldsExactlyAndCaseInsensitively() {
        LoggingInterceptor custom = new LoggingInterceptor(true, 100, java.util.List.of("idNumber", "a.b"));
        String json = "{\"IDNUMBER\":\"A123\",\"idNumberNote\":\"keep\",\"a.b\":\"x\",\"axb\":\"y\"}";
        String out = custom.redact(json);
        assertThat(out).contains("\"IDNUMBER\":\"***\"").contains("\"a.b\":\"***\"");
        assertThat(out).contains("\"idNumberNote\":\"keep\"").contains("\"axb\":\"y\"");
        assertThat(custom.redact("idNumber=A123&x=1")).isEqualTo("idNumber=***&x=1");
        // default instance does not know the extra names
        assertThat(DEFAULT.redact("idNumber=A123")).isEqualTo("idNumber=A123");
    }

    @Test
    void beforeRequestNeverChangesTheRequest() {
        HttpRequest r = HttpRequest.post("http://x/y").header("Content-Type", "application/json").body("{\"password\":\"p\"}").build();
        assertThat(new LoggingInterceptor(true, 10).beforeRequest(r)).isSameAs(r);
        assertThat(new LoggingInterceptor().beforeRequest(r)).isSameAs(r);
    }
}
