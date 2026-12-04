package kr.system.reselling.shoes.service.catalog.application.exception.handler;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.application.exception.ErrorDTO;
import kr.system.reselling.shoes.application.exception.handler.BaseExceptionHandler;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class CatalogExceptionHandler extends BaseExceptionHandler {

    @ResponseBody
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ErrorDTO handleInvalidRequest(final @NonNull MethodArgumentNotValidException exception) {
        final String message = exception.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage() == null
                        ? error.getObjectName() + " is invalid"
                        : error.getDefaultMessage())
                .distinct()
                .collect(java.util.stream.Collectors.joining("--"));
        return ErrorDTO.builder()
                .code(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(message)
                .build();
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(CatalogNotFoundException.class)
    public ErrorDTO handleNotFound(final @NonNull CatalogNotFoundException exception) {
        log.error(exception.getMessage(), exception);
        return ErrorDTO.builder()
                .code(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message(exception.getMessage())
                .build();
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(CatalogDomainException.class)
    public ErrorDTO handleDomainException(final @NonNull CatalogDomainException exception) {
        log.error(exception.getMessage(), exception);
        return ErrorDTO.builder()
                .code(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(exception.getMessage())
                .build();
    }

}
