package com.company.sdk.core;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ResultTest {

    @Test
    void okCarriesData() {
        Result<String> r = Result.ok("hi");
        assertThat(r.success()).isTrue();
        assertThat(r.data()).isEqualTo("hi");
    }

    @Test
    void failCarriesMessage() {
        Result<String> r = Result.fail("boom");
        assertThat(r.success()).isFalse();
        assertThat(r.message()).isEqualTo("boom");
    }
}
