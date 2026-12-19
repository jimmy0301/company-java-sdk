package com.company.sdk.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class BodyMaskerTest {

    @Test
    void masksBuiltInJsonAndFormFields() {
        BodyMasker m = new BodyMasker();
        assertThat(m.mask("{\"user\":\"bob\",\"password\":\"x\"}")).isEqualTo("{\"user\":\"bob\",\"password\":\"***\"}");
        assertThat(m.mask("a=1&token=abc")).isEqualTo("a=1&token=***");
    }

    @Test
    void masksExtraFieldsByWholeName() {
        BodyMasker m = new BodyMasker(List.of("idNumber"));
        assertThat(m.mask("{\"IDNUMBER\":\"A1\",\"idNumberNote\":\"k\"}")).isEqualTo("{\"IDNUMBER\":\"***\",\"idNumberNote\":\"k\"}");
    }

    @Test
    void recognisesTextualContentTypes() {
        assertThat(BodyMasker.isTextual("application/json; charset=utf-8")).isTrue();
        assertThat(BodyMasker.isTextual("application/octet-stream")).isFalse();
        assertThat(BodyMasker.isTextual(null)).isFalse();
    }
}
