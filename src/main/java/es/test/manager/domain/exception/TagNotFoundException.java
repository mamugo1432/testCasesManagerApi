package es.test.manager.domain.exception;

/** The tag is not associated with the test case. It is answered as a 404 (RF-039, RF-065). */
public class TagNotFoundException extends RuntimeException {

    public TagNotFoundException() {
        super("Etiqueta no encontrada");
    }
}
