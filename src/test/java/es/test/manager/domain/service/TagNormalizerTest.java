package es.test.manager.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.model.TagName;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

/** Core normalization of tag names: Unicode trim, case, NFC/NFD and the preserved ñ (RF-058 a RF-062). */
class TagNormalizerTest {

    private final TagNormalizer normalizer = new TagNormalizer();

    @Test
    void trimsAsciiAndUnicodeSpacesFromTheVisibleName() {
        TagName tagName = normalizer.normalize(0, "\u00A0\u2003\u3000  Regresión  \u3000\u2003\u00A0");

        assertThat(tagName.getVisibleName()).isEqualTo("Regresión");
        assertThat(tagName.getNormalizedName()).isEqualTo("regresion");
    }

    @Test
    void lowercasesWithLocaleRoot() {
        assertThat(normalizer.normalize(0, "I").getNormalizedName()).isEqualTo("i");
        assertThat(normalizer.normalize(0, "İ").getNormalizedName()).isEqualTo("i");
        assertThat(normalizer.normalize(0, "REGRESION").getNormalizedName()).isEqualTo("regresion");
    }

    @Test
    void removesAccentsDiaeresisAndCedillas() {
        assertThat(normalizer.normalize(0, "Ünïcödé Ç").getNormalizedName()).isEqualTo("unicode c");
    }

    @Test
    void preservesAPrecomposedEnye() {
        assertThat(normalizer.normalize(0, "cañón").getNormalizedName()).isEqualTo("cañon");
    }

    @Test
    void preservesADecomposedEnye() {
        assertThat(normalizer.normalize(0, "can\u0303o\u0301n").getNormalizedName())
                .isEqualTo("cañon");
    }

    @Test
    void treatsEnyeVariantsAsTheSameTagButNotAsCanon() {
        String withAccent = normalizer.normalize(0, "cañón").getNormalizedName();
        String withoutAccent = normalizer.normalize(0, "cañon").getNormalizedName();
        String canon = normalizer.normalize(0, "canon").getNormalizedName();

        assertThat(withAccent).isEqualTo(withoutAccent);
        assertThat(withAccent).isNotEqualTo(canon);
    }

    @Test
    void keepsInteriorSpacesWithoutCollapsingThem() {
        TagName tagName = normalizer.normalize(0, "Nueva  Prueba");

        assertThat(tagName.getVisibleName()).isEqualTo("Nueva  Prueba");
        assertThat(tagName.getNormalizedName()).isEqualTo("nueva  prueba");
    }

    @Test
    void doesNotApplyAdditionalCaseFolding() {
        assertThat(normalizer.normalize(0, "Straße").getNormalizedName()).isEqualTo("straße");
        assertThat(normalizer.normalize(0, "Straße").getNormalizedName())
                .isNotEqualTo(normalizer.normalize(0, "Strasse").getNormalizedName());
    }

    @Test
    void rejectsANullTagName() {
        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, null));
    }

    @Test
    void rejectsAnEmptyVisibleName() {
        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, ""));
        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, "   "));
        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, "\u00A0\u2003\u3000"));
    }

    @Test
    void rejectsANameWhoseNormalizedFormIsEmpty() {
        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, "\u0301"));
    }

    @Test
    void acceptsANormalizedNameOfFiftyUnitsAndRejectsFiftyOne() {
        assertThat(normalizer.normalize(0, "a".repeat(50)).getNormalizedName()).hasSize(50);

        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, "a".repeat(51)));
    }

    @Test
    void measuresTheNormalizedNameInUtf16Units() {
        String twentyFiveEmojis = "\uD83D\uDE00".repeat(25);
        String twentySixEmojis = "\uD83D\uDE00".repeat(26);

        assertThat(normalizer.normalize(0, twentyFiveEmojis).getNormalizedName())
                .hasSize(50);
        assertInvalidTagWithIndex(0, () -> normalizer.normalize(0, twentySixEmojis));
    }

    @Test
    void trimsNbspAtTheEdgesButKeepsInteriorNbsp() {
        TagName tagName = normalizer.normalize(0, "\u00A0foo\u00A0bar\u00A0");

        assertThat(tagName.getVisibleName()).isEqualTo("foo\u00A0bar");
        assertThat(tagName.getNormalizedName()).isEqualTo("foo\u00A0bar");
    }

    @Test
    void reportsTheRequestIndexInTheException() {
        assertInvalidTagWithIndex(3, () -> normalizer.normalize(3, "  "));
    }

    private void assertInvalidTagWithIndex(int index, ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(InvalidTagNameException.class, exception -> assertThat(exception.getIndex())
                        .isEqualTo(index));
    }
}
