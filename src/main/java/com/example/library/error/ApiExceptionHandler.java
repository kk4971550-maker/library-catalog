package com.example.library.error;

import java.util.*;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
  @ExceptionHandler(DomainException.class)
  ResponseEntity<Object> domain(DomainException ex, WebRequest request) {
    return problem(ex.status(), ex.getMessage(), Map.of(), request);
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    Map<String, List<String>> errors = new TreeMap<>();
    ex.getBindingResult()
        .getFieldErrors()
        .forEach(
            e ->
                errors
                    .computeIfAbsent(e.getField(), k -> new ArrayList<>())
                    .add(e.getDefaultMessage()));
    return problem(status, "Request validation failed", errors, request);
  }

  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    Map<String, List<String>> errors = new TreeMap<>();
    ex.getParameterValidationResults()
        .forEach(
            r -> {
              String name =
                  Objects.toString(r.getMethodParameter().getParameterName(), "parameter");
              errors.put(
                  name,
                  r.getResolvableErrors().stream()
                      .map(e -> Objects.toString(e.getDefaultMessage(), "Invalid value"))
                      .toList());
            });
    return problem(status, "Request validation failed", errors, request);
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    return problem(
        status,
        "Malformed JSON or invalid field value",
        Map.of("body", List.of("Check JSON syntax, UUIDs, numbers and membership tier")),
        request);
  }

  @Override
  protected ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    return problem(
        status,
        "Invalid request parameter",
        Map.of(Objects.toString(ex.getPropertyName(), "parameter"), List.of("Invalid value")),
        request);
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    ProblemDetail detail =
        ProblemDetail.forStatusAndDetail(
            status,
            status.is5xxServerError()
                ? "An unexpected error occurred"
                : "Request could not be processed");
    detail.setProperty("errors", Map.of());
    return super.handleExceptionInternal(ex, detail, headers, status, request);
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Object> unexpected(Exception ex, WebRequest request) {
    logger.error("Unexpected request failure", ex);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", Map.of(), request);
  }

  private ResponseEntity<Object> problem(
      HttpStatusCode status, String message, Object errors, WebRequest request) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
    detail.setProperty("errors", errors);
    return super.handleExceptionInternal(
        new RuntimeException(), detail, new HttpHeaders(), status, request);
  }
}
