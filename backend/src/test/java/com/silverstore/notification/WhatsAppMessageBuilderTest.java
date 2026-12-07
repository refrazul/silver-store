package com.silverstore.notification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WhatsAppMessageBuilderTest {

    private final WhatsAppMessageBuilder builder = new WhatsAppMessageBuilder();

    @Test
    void buildsWaMeLinkWithEncodedText() {
        String link = builder.link("+52 1 55 1234 5678", "Hola, pedido PED-1 & más");
        assertThat(link).startsWith("https://wa.me/5215512345678?text=");
        assertThat(link).contains("%20").doesNotContain("+").doesNotContain(" ");
    }

    @Test
    void prefixesMexicanCountryCodeForTenDigitNumbers() {
        assertThat(builder.link("5512345678", "x")).startsWith("https://wa.me/525512345678");
    }

    @Test
    void returnsNullWithoutValidNumber() {
        assertThat(builder.link(null, "x")).isNull();
        assertThat(builder.link("123", "x")).isNull();
    }
}
