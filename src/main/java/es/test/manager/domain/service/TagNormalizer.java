package es.test.manager.domain.service;

import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.model.TagName;
import java.text.Normalizer;
import java.util.Locale;

/**
 * Pure domain service that normalizes tag names: Unicode trim for the visible name and Unicode
 * trim, {@code Locale.ROOT} lowercase, NFC, NFD without {@code Mn} marks except U+0303 after an
 * {@code n}, and a final NFC (RF-058 a RF-066).
 */
public class TagNormalizer {

    private static final int COMBINING_TILDE = 0x0303;
    private static final int MAX_NORMALIZED_LENGTH = 50;

    /**
     * Normalizes one received tag name.
     *
     * @param index position of the tag in the request, used by the {@code tags[i]} error field
     * @param raw name exactly as received
     * @return the visible name after the Unicode trim and the normalized lookup key
     * @throws InvalidTagNameException if the visible name is empty, the normalized name is empty or
     *     the normalized name exceeds 50 UTF-16 units
     */
    public TagName normalize(int index, String raw) {
        String visibleName = trimUnicode(raw == null ? "" : raw);
        if (visibleName.isEmpty()) {
            throw new InvalidTagNameException(index, "El nombre de la etiqueta no puede estar vacío");
        }
        String normalized = visibleName.toLowerCase(Locale.ROOT);
        normalized = Normalizer.normalize(normalized, Normalizer.Form.NFC);
        normalized = removeDiacritics(normalized);
        if (normalized.isEmpty()) {
            throw new InvalidTagNameException(index, "El nombre de la etiqueta no es válido");
        }
        if (normalized.length() > MAX_NORMALIZED_LENGTH) {
            throw new InvalidTagNameException(index, "El nombre de la etiqueta no puede superar los 50 caracteres");
        }
        return new TagName(visibleName, normalized);
    }

    private String trimUnicode(String value) {
        int start = 0;
        int end = value.length();
        while (start < end) {
            int codePoint = value.codePointAt(start);
            if (!isSpace(codePoint)) {
                break;
            }
            start += Character.charCount(codePoint);
        }
        while (end > start) {
            int codePoint = value.codePointBefore(end);
            if (!isSpace(codePoint)) {
                break;
            }
            end -= Character.charCount(codePoint);
        }
        return value.substring(start, end);
    }

    private boolean isSpace(int codePoint) {
        return Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint);
    }

    private String removeDiacritics(String value) {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        StringBuilder result = new StringBuilder(decomposed.length());
        int previous = -1;
        for (int offset = 0; offset < decomposed.length(); ) {
            int codePoint = decomposed.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (Character.getType(codePoint) == Character.NON_SPACING_MARK) {
                if (codePoint == COMBINING_TILDE && previous == 'n') {
                    result.appendCodePoint(codePoint);
                    previous = codePoint;
                }
                continue;
            }
            result.appendCodePoint(codePoint);
            previous = codePoint;
        }
        return Normalizer.normalize(result.toString(), Normalizer.Form.NFC);
    }
}
