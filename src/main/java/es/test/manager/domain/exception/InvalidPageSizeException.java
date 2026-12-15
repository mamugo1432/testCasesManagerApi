package es.test.manager.domain.exception;

/**
 * The requested page size is outside the allowed range. It is answered as a 400 on field {@code
 * size} (RF-025, RF-075).
 */
public class InvalidPageSizeException extends RuntimeException {

    public InvalidPageSizeException() {
        super("El tamaño de página debe estar entre 1 y 100");
    }
}
