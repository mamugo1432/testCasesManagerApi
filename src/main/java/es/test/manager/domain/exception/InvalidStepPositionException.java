package es.test.manager.domain.exception;

/**
 * The requested step position is not an existing position or the next one. It is answered as a 400
 * on field {@code position} (RF-050, RF-053, RF-075).
 */
public class InvalidStepPositionException extends RuntimeException {

    public InvalidStepPositionException() {
        super("La posición del paso no es válida");
    }
}
