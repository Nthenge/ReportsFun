package com.heritage.reportservice.exception;

import com.heritage.reportservice.dto.response.BaseApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<BaseApiResponse<?>> buildResponse(String message, HttpStatus status) {
        return ResponseEntity.status(status).body(
                BaseApiResponse.builder()
                        .status(0)
                        .message(message)
                        .data(null)
                        .build()
        );
    }


    @ExceptionHandler(ReportExceptions.ResourceNotFoundException.class)
    public ResponseEntity<BaseApiResponse<?>> handleNotFound(ReportExceptions.ResourceNotFoundException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        return buildResponse(ex.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ReportExceptions.BadRequestException.class)
    public ResponseEntity<BaseApiResponse<?>> handleBadRequest(ReportExceptions.BadRequestException ex) {
        log.warn("Bad Request: {}", ex.getMessage());
        return buildResponse(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ReportExceptions.UnauthorizedException.class)
    public ResponseEntity<BaseApiResponse<?>> handleUnauthorized(ReportExceptions.UnauthorizedException ex) {
        log.warn("Unauthorized: {}", ex.getMessage());
        return buildResponse(ex.getMessage(), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(ReportExceptions.ForbiddenException.class)
    public ResponseEntity<BaseApiResponse<?>> handleForbidden(ReportExceptions.ForbiddenException ex) {
        log.warn("Forbidden: {}", ex.getMessage());
        return buildResponse(ex.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(ReportExceptions.FailedToReadMultiPartFile.class)
    public ResponseEntity<BaseApiResponse<?>> handleMultipartError(ReportExceptions.FailedToReadMultiPartFile ex) {
        log.error("File processing error: {}", ex.getMessage());
        return buildResponse(ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseApiResponse<?>> handleValidationException(MethodArgumentNotValidException ex) {
        String errorMessage = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Validation failed");

        log.warn("Validation error: {}", errorMessage);
        return buildResponse(errorMessage, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseApiResponse<?>> handleAll(Exception ex) {
        log.error("Unexpected error: ", ex);
        return buildResponse("An internal server error occurred", HttpStatus.INTERNAL_SERVER_ERROR);
    }
}