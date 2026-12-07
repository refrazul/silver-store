package com.silverstore.product.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.silverstore.product.dto.ProductDtos.VariantRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductHelpersTest {

    @Test
    void variantNameIsBuiltFromAttributes() {
        assertThat(VariantService.variantName(new VariantRequest("A", null, "7", "Corazón", "Brillante", null, true, null)))
                .isEqualTo("Talla 7 · Corazón · Brillante");
        assertThat(VariantService.variantName(new VariantRequest("A", " ", null, null, null, null, true, null)))
                .isEqualTo("Única");
        assertThat(VariantService.variantName(new VariantRequest("A", "45 cm", null, null, null, null, true, null)))
                .isEqualTo("45 cm");
    }

    @Test
    void csvEscapingNeutralizesFormulasAndQuotes() {
        assertThat(ProductExportService.escape("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
        assertThat(ProductExportService.escape("Anillo, corazón")).isEqualTo("\"Anillo, corazón\"");
        assertThat(ProductExportService.escape(new BigDecimal("-1.50"))).isEqualTo("-1.50");
        assertThat(ProductExportService.escape(null)).isEmpty();
    }

    @Test
    void skuIsNormalized() {
        assertThat(ProductService.normalizeSku(" ani-001-07 ")).isEqualTo("ANI-001-07");
    }
}
