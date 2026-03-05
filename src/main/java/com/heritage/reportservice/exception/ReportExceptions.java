package com.heritage.reportservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ReportExceptions extends RuntimeException {
    private final HttpStatus status;

    public ReportExceptions(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public ReportExceptions(String message, Throwable cause, HttpStatus status) {
        super(message, cause);
        this.status = status;
    }


    public static class ResourceNotFoundException extends ReportExceptions {
        public ResourceNotFoundException(String message) {
            super(message, HttpStatus.NOT_FOUND);
        }
    }

    public static class UnauthorizedException extends ReportExceptions {
        public UnauthorizedException(String message) {
            super(message, HttpStatus.UNAUTHORIZED);
        }
    }

    public static class BadRequestException extends ReportExceptions {
        public BadRequestException(String message) {
            super(message, HttpStatus.BAD_REQUEST);
        }
    }

    public static class ForbiddenException extends ReportExceptions {
        public ForbiddenException(String message) {
            super(message, HttpStatus.FORBIDDEN);
        }
    }

    public static class FailedToReadMultiPartFile extends ReportExceptions {
        public FailedToReadMultiPartFile(String message) {
            super(message, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}


