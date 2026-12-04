package com.example.agendasaas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * The colour a company picks must be readable: white text on it and it as text on the page background, both at least 4.5 (WCAG AA).
 * Ratios checked against docs/entrega-03 §6: the default brand gives 6.16 and 6.60.
 */
class BrandRulesTest {

    @Test
    void contrastIsMeasuredWithTheWcagFormula() {
        assertThat(BrandRules.contrast("#FFFFFF", "#000000")).isEqualTo(21.0, org.assertj.core.data.Offset.offset(0.01));
        assertThat(BrandRules.contrast("#3A5BA0", "#FFFFFF")).isEqualTo(6.60, org.assertj.core.data.Offset.offset(0.01));
        assertThat(BrandRules.contrast("#3A5BA0", BrandRules.PAGE_BACKGROUND)).isEqualTo(6.16, org.assertj.core.data.Offset.offset(0.01));
    }

    @Test
    void aReadableColourPasses() {
        BrandRules.validate("#3A5BA0", 8);
        BrandRules.validate("#0B6E4F", 4);
        BrandRules.validate(null, null); // a company without a brand uses the default
    }

    @Test
    void aColourTooLightForWhiteTextIsRejected() {
        assertThatThrownBy(() -> BrandRules.validate("#FFD166", 8)).isInstanceOf(InvalidBrandException.class).hasMessageContaining("4.5");
    }

    @Test
    void aColourThatIsNotSixHexDigitsIsRejected() {
        for (String bad : new String[] { "red", "3A5BA0", "#3A5BA", "#3A5BA0FF", "#GGGGGG", "" }) {
            assertThatThrownBy(() -> BrandRules.validate(bad, 8)).as(bad).isInstanceOf(InvalidBrandException.class);
        }
    }

    @Test
    void theRadiusStaysBetweenFourAndTwelve() {
        BrandRules.validate("#3A5BA0", 4);
        BrandRules.validate("#3A5BA0", 12);
        assertThatThrownBy(() -> BrandRules.validate("#3A5BA0", 3)).isInstanceOf(InvalidBrandException.class);
        assertThatThrownBy(() -> BrandRules.validate("#3A5BA0", 13)).isInstanceOf(InvalidBrandException.class);
    }
}
