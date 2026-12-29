package com.gustavogebhardt.atende.shared;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DemoLocaleTest {

    @Test
    void normalizesEnglishAndDefaultsToPortuguese() {
        assertThat(DemoLocale.normalize("en")).isEqualTo("en");
        assertThat(DemoLocale.normalize("en-US")).isEqualTo("en");
        assertThat(DemoLocale.normalize("pt-BR")).isEqualTo("pt-BR");
        assertThat(DemoLocale.normalize(null)).isEqualTo("pt-BR");
        assertThat(DemoLocale.firstPresent(null, "en")).isEqualTo("en");
        assertThat(DemoLocale.english("en")).isTrue();
    }
}
