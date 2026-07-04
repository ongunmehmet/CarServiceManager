package org.example.carservicemanager.error;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;


@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), "NOT_FOUND");
    }

    @ExceptionHandler(DuplicateLicensePlateException.class)
    ProblemDetail handleDuplicatePlate(DuplicateLicensePlateException ex) {
        ProblemDetail pd = problem(HttpStatus.CONFLICT, "Duplicate License Plate",
                ex.getMessage(), "DUPLICATE_LICENSE_PLATE");
        pd.setProperty("licensePlate", ex.getLicensePlate());
        return pd;
    }

    @ExceptionHandler(InvalidTransitionException.class)
    ProblemDetail handleInvalidTransition(InvalidTransitionException ex) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Invalid Status Transition",
                ex.getMessage(), "INVALID_STATUS_TRANSITION");
        pd.setProperty("from", ex.getFrom());
        pd.setProperty("to", ex.getTo());
        return pd;
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    ProblemDetail handleBusinessRule(BusinessRuleViolationException ex) {
        return problem(HttpStatus.CONFLICT, "Business Rule Violation", ex.getMessage(), ex.getCode());
    }

    /** Both the explicit version pre-check and the @Version DB safety net land here. */
    @ExceptionHandler({StaleUpdateException.class, ObjectOptimisticLockingFailureException.class})
    ProblemDetail handleStale(Exception ex) {
        String detail = ex instanceof StaleUpdateException
                ? ex.getMessage()
                : "The record was modified by another user. Please refresh and retry.";
        return problem(HttpStatus.CONFLICT, "Stale Update", detail, "STALE_UPDATE");
    }


    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Validation Failed",
                "One or more fields are invalid", "VALIDATION_FAILED");
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (var error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        pd.setProperty("errors", fieldErrors);
        return ResponseEntity.badRequest().body(pd);
    }

    /** @Positive vb. path/param kısıtları ihlal edilince (örn. GET /api/cars/-5). */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Validation Failed",
                "One or more request parameters are invalid", "VALIDATION_FAILED");
        List<String> errors = ex.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .toList();
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Malformed Request",
                "Request body is missing or not valid JSON", "MALFORMED_REQUEST");
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String allowed = ex.getRequiredType() != null && ex.getRequiredType().isEnum()
                ? " Allowed: " + List.of(ex.getRequiredType().getEnumConstants())
                : "";
        return problem(HttpStatus.BAD_REQUEST, "Invalid Parameter",
                "Parameter '" + ex.getName() + "' has an invalid value." + allowed, "INVALID_PARAMETER");
    }


    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ProblemDetail handleDataAccess(Exception ex) {
        log.error("Data access failure", ex);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service Unavailable",
                "A required data store is temporarily unavailable. Please retry shortly.",
                "DATA_STORE_UNAVAILABLE");
    }

    /** Last resort: never leak a stack trace or the framework's default error page. */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred.", "INTERNAL_ERROR");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        pd.setProperty("code", code);
        return pd;
    }

    
}
