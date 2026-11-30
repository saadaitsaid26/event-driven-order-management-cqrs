package com.enset.ordermanagement.inventory.api;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.axonframework.queryhandling.QueryExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletionException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({CategoryNotFoundException.class, ProductNotFoundException.class, AggregateNotFoundException.class})
    public ResponseEntity<ProblemDetail> handleNotFound(RuntimeException exception) {
        return problem(HttpStatus.NOT_FOUND, "Resource not found", exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request validation failed");
        detail.setTitle("Invalid request");
        detail.setType(URI.create("urn:problem:validation"));
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        detail.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(detail);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid inventory data", exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ProblemDetail> handleIllegalState(IllegalStateException exception) {
        return problem(HttpStatus.CONFLICT, "Invalid inventory state", exception.getMessage());
    }

    @ExceptionHandler({CommandExecutionException.class, QueryExecutionException.class, CompletionException.class})
    public ResponseEntity<ProblemDetail> handleGatewayFailure(RuntimeException exception) {
        Throwable cause = unwrapCause(exception);
        if (cause instanceof CategoryNotFoundException
                || cause instanceof ProductNotFoundException
                || cause instanceof AggregateNotFoundException) {
            return problem(HttpStatus.NOT_FOUND, "Resource not found", cause.getMessage());
        }
        if (cause instanceof IllegalArgumentException) {
            return problem(HttpStatus.BAD_REQUEST, "Invalid inventory data", cause.getMessage());
        }
        if (cause instanceof IllegalStateException) {
            return problem(HttpStatus.CONFLICT, "Invalid inventory state", cause.getMessage());
        }
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Operation failed", exception.getMessage());
    }

    private Throwable unwrapCause(Throwable throwable) {
        Throwable current = throwable;
        while (current != null && (current instanceof CommandExecutionException
                || current instanceof QueryExecutionException
                || current instanceof CompletionException)) {
            if (current.getCause() == null) {
                break;
            }
            current = current.getCause();
        }
        return current;
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail == null ? title : detail);
        problem.setTitle(title);
        problem.setType(URI.create("urn:problem:" + status.value()));
        return ResponseEntity.status(status).body(problem);
    }
}
