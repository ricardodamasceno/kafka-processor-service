package com.event.producer.adapter.web;

import com.event.producer.application.shared.ConflictException;
import com.event.producer.application.shared.NotFoundException;
import com.event.producer.application.shared.PublishFailedException;
import com.event.producer.domain.shared.DomainValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Translates exceptions from the inner layers into HTTP responses (RFC 9457 "problem details"):
 * not found to 404, a conflict with existing data to 409, a broken domain rule to 400, and
 * an event that could not be published to 503.
 * The domain and application layers throw plain exceptions; only this web class knows about
 * status codes. The parent class already maps framework errors (invalid JSON, bad request
 * body validation, bad path variable) to 400.
 */
@Slf4j
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail handleConflict(ConflictException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DomainValidationException.class)
    ProblemDetail handleDomainValidation(DomainValidationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    /** The detail is fixed: the message of the exception names internal topics. */
    @ExceptionHandler(PublishFailedException.class)
    ProblemDetail handlePublishFailed(PublishFailedException exception) {
        log.error("Could not publish an event", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "The request could not be processed, try again later");
    }
}
