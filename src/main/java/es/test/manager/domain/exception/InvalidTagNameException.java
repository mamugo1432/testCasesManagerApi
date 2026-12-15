package es.test.manager.domain.exception;

/**
 * A tag name is invalid: empty after the Unicode trim, or its normalized form is empty or longer
 * than 50 UTF-16 units. The field identifies the offending input, {@code tags[i]} for the test
 * case payloads or {@code name} for the single-tag endpoint (RF-015, RF-060, RF-061, RF-075).
 */
public class InvalidTagNameException extends RuntimeException {

    private final String field;
    private final int index;

    public InvalidTagNameException(int index, String message) {
        this("tags[" + index + "]", index, message);
    }

    public InvalidTagNameException(String field, String message) {
        this(field, -1, message);
    }

    private InvalidTagNameException(String field, int index, String message) {
        super(message);
        this.field = field;
        this.index = index;
    }

    public String getField() {
        return field;
    }

    public int getIndex() {
        return index;
    }
}
