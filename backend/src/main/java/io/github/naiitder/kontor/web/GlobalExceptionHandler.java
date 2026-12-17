package io.github.naiitder.kontor.web;

import io.github.naiitder.kontor.account.AccountNotFoundException;
import io.github.naiitder.kontor.account.InvalidDateRangeException;
import io.github.naiitder.kontor.journal.JournalEntryNotFoundException;
import io.github.naiitder.kontor.ledger.InsufficientFundsException;
import io.github.naiitder.kontor.ledger.InvalidJournalEntryException;
import io.github.naiitder.kontor.transfer.IdempotencyKeyConflictException;
import io.github.naiitder.kontor.transfer.InvalidTransferException;
import io.github.naiitder.kontor.transfer.TransferNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String PROBLEM_TYPE_BASE = "https://kontor.example/problems/";

    // 404

    @ExceptionHandler({AccountNotFoundException.class, TransferNotFoundException.class,
    JournalEntryNotFoundException.class})
    ProblemDetail handleNotFound(RuntimeException ex){
        return problem(HttpStatus.NOT_FOUND, "not-found", "Resource not found", ex.getMessage());
    }

    // 422

    @ExceptionHandler(InsufficientFundsException.class)
    ProblemDetail handleInsufficientFunds(InsufficientFundsException ex){
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "insufficient-funds", "Insufficient funds", ex.getMessage());
    }

    @ExceptionHandler({InvalidJournalEntryException.class, InvalidTransferException.class})
    ProblemDetail handleInvalidOperation(RuntimeException ex){
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "invalid-operation", "Operation not allowed", ex.getMessage());
    }

    @ExceptionHandler(IdempotencyKeyConflictException.class)
    ProblemDetail handleIdempotencyConflict(IdempotencyKeyConflictException ex){
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "idempotency-key-reused",
                "Idempotency key reused", ex.getMessage());
    }

    //400

    @ExceptionHandler(InvalidDateRangeException.class)
    ProblemDetail handleInvalidDateRange(InvalidDateRangeException ex){
        return problem(HttpStatus.BAD_REQUEST, "invalid-date-range", "Invalid date range", ex.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ){
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation-error",
                "Invalid request", "One or more fields are invalid");
        problem.setProperty("errors",errors);
        return ResponseEntity.badRequest().body(problem);
    }

    //409

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex){
        log.warn("Data integrity violation",ex);
        return problem(HttpStatus.CONFLICT, "conflict", "Conflict",
                "The request conflicts with the current state of the resource. Please retry.");
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    ProblemDetail handleConcurrencyFailure(ConcurrencyFailureException ex){
        log.warn("Concurrency failure", ex);
        return problem(HttpStatus.CONFLICT, "concurrent-update", "Concurrent update",
                "The resource was being modified by another request. Please retry.");
    }

    //500


    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex){
        log.error("Unexpected error",ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Internal server error",
                "An unexpected error ocurred.");
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,detail);
        problem.setType(URI.create(PROBLEM_TYPE_BASE+type));
        problem.setTitle(title);
        return problem;
    }
}
