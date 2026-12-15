package es.test.manager.infraestructure.exception;

import es.test.manager.application.dto.error.ApiError;
import es.test.manager.application.dto.error.FieldError;
import es.test.manager.domain.exception.InvalidCredentialsException;
import es.test.manager.domain.exception.InvalidEmailException;
import es.test.manager.domain.exception.InvalidPageException;
import es.test.manager.domain.exception.InvalidPageSizeException;
import es.test.manager.domain.exception.InvalidStepPositionException;
import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.exception.InvalidTestCaseStateException;
import es.test.manager.domain.exception.InvalidTokenException;
import es.test.manager.domain.exception.InvalidUsernameException;
import es.test.manager.domain.exception.ProjectLimitExceededException;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.exception.TagNotFoundException;
import es.test.manager.domain.exception.TestCaseNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Translates domain exceptions and validation errors into structured HTTP responses. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        List<FieldError> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldError(error.getField(), error.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(new ApiError("Datos de entrada inválidos", fields));
    }

    @ExceptionHandler(InvalidUsernameException.class)
    public ResponseEntity<ApiError> handleInvalidUsername(InvalidUsernameException exception) {
        FieldError field = new FieldError(InvalidUsernameException.FIELD, exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage(), List.of(field)));
    }

    @ExceptionHandler(InvalidEmailException.class)
    public ResponseEntity<ApiError> handleInvalidEmail(InvalidEmailException exception) {
        FieldError field = new FieldError(InvalidEmailException.FIELD, exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage(), List.of(field)));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiError> handleInvalidToken(InvalidTokenException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(ProjectNotFoundException.class)
    public ResponseEntity<ApiError> handleProjectNotFound(ProjectNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(ProjectLimitExceededException.class)
    public ResponseEntity<ApiError> handleProjectLimit(ProjectLimitExceededException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(TestCaseNotFoundException.class)
    public ResponseEntity<ApiError> handleTestCaseNotFound(TestCaseNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(TagConflictException.class)
    public ResponseEntity<ApiError> handleTagConflict(TagConflictException exception) {
        FieldError field = new FieldError(exception.getField(), exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage(), List.of(field)));
    }

    @ExceptionHandler(TagNotFoundException.class)
    public ResponseEntity<ApiError> handleTagNotFound(TagNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(InvalidTagNameException.class)
    public ResponseEntity<ApiError> handleInvalidTagName(InvalidTagNameException exception) {
        FieldError field = new FieldError(exception.getField(), exception.getMessage());
        return ResponseEntity.badRequest().body(new ApiError("Datos de entrada inválidos", List.of(field)));
    }

    @ExceptionHandler(InvalidPageException.class)
    public ResponseEntity<ApiError> handleInvalidPage(InvalidPageException exception) {
        FieldError field = new FieldError("page", exception.getMessage());
        return ResponseEntity.badRequest().body(new ApiError(exception.getMessage(), List.of(field)));
    }

    @ExceptionHandler(InvalidPageSizeException.class)
    public ResponseEntity<ApiError> handleInvalidPageSize(InvalidPageSizeException exception) {
        FieldError field = new FieldError("size", exception.getMessage());
        return ResponseEntity.badRequest().body(new ApiError(exception.getMessage(), List.of(field)));
    }

    @ExceptionHandler(InvalidStepPositionException.class)
    public ResponseEntity<ApiError> handleInvalidStepPosition(InvalidStepPositionException exception) {
        FieldError field = new FieldError("position", exception.getMessage());
        return ResponseEntity.badRequest().body(new ApiError(exception.getMessage(), List.of(field)));
    }

    @ExceptionHandler(InvalidTestCaseStateException.class)
    public ResponseEntity<ApiError> handleInvalidTestCaseState(InvalidTestCaseStateException exception) {
        FieldError field = new FieldError("expectedResult", exception.getMessage());
        return ResponseEntity.badRequest().body(new ApiError("Datos de entrada inválidos", List.of(field)));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        if ("page".equals(exception.getName())) {
            FieldError field = new FieldError("page", "La página no es válida");
            return ResponseEntity.badRequest().body(new ApiError("La página no es válida", List.of(field)));
        }
        if ("size".equals(exception.getName())) {
            FieldError field = new FieldError("size", "El tamaño de página no es válido");
            return ResponseEntity.badRequest().body(new ApiError("El tamaño de página no es válido", List.of(field)));
        }
        if ("position".equals(exception.getName())) {
            FieldError field = new FieldError("position", "La posición del paso no es válida");
            return ResponseEntity.badRequest().body(new ApiError("La posición del paso no es válida", List.of(field)));
        }
        return ResponseEntity.badRequest().body(new ApiError("Identificador no válido"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNotReadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(new ApiError("Cuerpo de la petición inválido"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(new ApiError("Método HTTP no soportado"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(new ApiError("Tipo de contenido no soportado"));
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiError> handleNotAcceptable(HttpMediaTypeNotAcceptableException exception) {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiError("Tipo de contenido no aceptable"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("Recurso no encontrado"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ApiError("Error interno del servidor"));
    }
}
