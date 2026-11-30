package net.montaki.orders.common;

import org.axonframework.axonserver.connector.command.AxonServerRemoteCommandHandlingException;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.NoHandlerForCommandException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler({CompletionException.class, CommandExecutionException.class, IllegalArgumentException.class,
            MethodArgumentNotValidException.class, AggregateNotFoundException.class, ResponseStatusException.class})
    ProblemDetail handle(Exception exception) {
        Throwable cause = exception instanceof CompletionException && exception.getCause() != null
                ? exception.getCause() : exception;
        if (cause instanceof ResponseStatusException status) {
            return status.getBody();
        }
        if (cause instanceof MethodArgumentNotValidException invalid) {
            var field = invalid.getBindingResult().getFieldError();
            return problem(HttpStatus.BAD_REQUEST, field == null ? "Invalid request"
                    : field.getField() + ": " + field.getDefaultMessage());
        }
        if (cause instanceof IllegalArgumentException) {
            return problem(HttpStatus.BAD_REQUEST, cause.getMessage());
        }
        if (cause instanceof CommandExecutionException execution) {
            Object details = execution.getDetails().orElse(null);
            if (details instanceof String message) {
                return problem(HttpStatus.CONFLICT, message);
            }
            if (execution.getCause() instanceof IllegalArgumentException invalid) {
                return problem(HttpStatus.BAD_REQUEST, invalid.getMessage());
            }
            cause = execution.getCause();
        }
        if (cause instanceof AggregateNotFoundException
                || cause instanceof AxonServerRemoteCommandHandlingException remote
                && remote.getExceptionDescriptions().stream().anyMatch(s -> s.startsWith(AggregateNotFoundException.class.getName()))) {
            return problem(HttpStatus.NOT_FOUND, "Aggregate not found");
        }
        if (cause instanceof NoHandlerForCommandException || cause instanceof TimeoutException) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "Message handler temporarily unavailable");
        }
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Could not process the message");
    }

    private ProblemDetail problem(HttpStatus status, String message) {
        return ProblemDetail.forStatusAndDetail(status, message);
    }
}
