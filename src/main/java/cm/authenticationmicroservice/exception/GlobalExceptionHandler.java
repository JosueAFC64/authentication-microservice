package cm.authenticationmicroservice.exception;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException ex,
            WebRequest request) {

        HttpStatus status = HttpStatus.BAD_REQUEST;
        String uri = obtenerUri(request);

        log.warn("IllegalArgumentException handled: {} - URI: {}", ex.getMessage(), uri, ex);

        ErrorResponse errorResponse = toErrorResponse(
                status,
                ex.getMessage(),
                uri
        );

        return ResponseEntity.status(status).body(errorResponse);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalStateException(
            IllegalStateException ex,
            WebRequest request) {

        HttpStatus status = HttpStatus.BAD_REQUEST;
        String uri = obtenerUri(request);

        log.warn("IllegalStateException handled: {} - URI: {}", ex.getMessage(), uri, ex);

        ErrorResponse errorResponse = toErrorResponse(
                status,
                ex.getMessage(),
                uri
        );

        return ResponseEntity.status(status).body(errorResponse);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEntityNotFoundException(
            EntityNotFoundException ex,
            WebRequest request) {

        HttpStatus status = HttpStatus.NOT_FOUND;
        String uri = obtenerUri(request);

        log.warn("EntityNotFoundException handled: {} - URI: {}", ex.getMessage(), uri, ex);

        ErrorResponse errorResponse = toErrorResponse(
                status,
                ex.getMessage(),
                uri
        );

        return ResponseEntity.status(status).body(errorResponse);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUsernameNotFoundException(
            UsernameNotFoundException ex,
            WebRequest request) {

        HttpStatus status = HttpStatus.UNAUTHORIZED;
        String uri = obtenerUri(request);

        log.warn("UsernameNotFoundException handled: {} - URI: {}", ex.getMessage(), uri, ex);

        ErrorResponse errorResponse = toErrorResponse(
                status,
                ex.getMessage(),
                uri
        );

        return ResponseEntity.status(status).body(errorResponse);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(
            Exception ex,
            WebRequest request) {

        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        String uri = obtenerUri(request);

        log.error("Unhandled exception: {} - URI: {}", ex.getMessage(), uri, ex);

        ErrorResponse errorResponse = toErrorResponse(
                status,
                ex.getMessage(),
                uri
        );

        return ResponseEntity.status(status).body(errorResponse);
    }

    private String obtenerUri(WebRequest request){
        String uri = request.getDescription(false);
        return uri.startsWith("uri=") ?
                uri.substring(4) : uri;
    }

    private ErrorResponse toErrorResponse(HttpStatus status, String message, String path){
        return new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path
        );
    }

}
