package com.silverstore.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.silverstore.common.util.Slugs;
import org.junit.jupiter.api.Test;

class SlugsTest {
    @Test
    void removesAccentsAndSymbols() {
        assertThat(Slugs.slugify("Anillo Corazón  Plata 925!")).isEqualTo("anillo-corazon-plata-925");
        assertThat(Slugs.slugify("Plata & Detalles")).isEqualTo("plata-y-detalles");
        assertThat(Slugs.slugify("--Ñandú--")).isEqualTo("nandu");
    }
}
