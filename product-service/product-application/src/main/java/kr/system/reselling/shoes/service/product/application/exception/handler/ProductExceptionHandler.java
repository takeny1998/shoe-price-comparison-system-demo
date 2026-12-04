package kr.system.reselling.shoes.service.product.application.exception.handler;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.application.exception.ErrorDTO;
import kr.system.reselling.shoes.application.exception.handler.BaseExceptionHandler;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.exception.ProfitCalculationNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ProductExceptionHandler extends BaseExceptionHandler {

    private static final Logger PRODUCT_LOG = LoggerFactory.getLogger(ProductExceptionHandler.class);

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
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(ProductDomainException.class)
    public ErrorDTO handleException(final @NonNull ProductDomainException domainException) {

        PRODUCT_LOG.error(domainException.getMessage(), domainException);

        return ErrorDTO.builder()
                .code(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(domainException.getMessage())
                .build();
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(ProductNotFoundException.class)
    public ErrorDTO handleException(final @NonNull ProductNotFoundException exception) {

        PRODUCT_LOG.error(exception.getMessage(), exception);

        return ErrorDTO.builder()
                .code(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message(exception.getMessage())
                .build();
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(ProfitCalculationNotFoundException.class)
    public ErrorDTO handleException(final @NonNull ProfitCalculationNotFoundException exception) {

        PRODUCT_LOG.error(exception.getMessage(), exception);

        return ErrorDTO.builder()
                .code(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message(exception.getMessage())
                .build();
    }
}
