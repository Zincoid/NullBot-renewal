package com.zincoid.nullbot.core.console.exception;

import com.zincoid.nullbot.spi.SpiException;
import com.zincoid.nullbot.core.platform.exception.BotException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 统一处理控制台接口异常，并按语义映射为 RFC 7807 ProblemDetail。
 * <p>Handles console API exceptions and maps them semantically to RFC 7807 ProblemDetail responses.</p>
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.zincoid.nullbot.core.console.controller")
public class ConsoleExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            @NonNull MethodArgumentNotValidException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(message -> message != null && !message.isBlank())
                .findFirst()
                .orElse("Invalid request content");
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        return handleExceptionInternal(ex, body, headers, HttpStatus.BAD_REQUEST, request);
    }

    /**
     * 按核心异常语义分类映射 HTTP 状态码。
     * <p>Maps a core exception to an HTTP status by its semantic kind.</p>
     *
     * @param e the core exception
     * @return the problem detail
     */
    @ExceptionHandler(BotException.class)
    public ProblemDetail handleBot(BotException e) {
        HttpStatus status = switch (e.kind()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case EXTERNAL -> HttpStatus.BAD_GATEWAY;
            case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (status.is5xxServerError())
            log.error("Console request failed: {}", status, e);
        return ProblemDetail.forStatusAndDetail(status, e.getMessage());
    }

    /**
     * 按 SPI 异常语义分类映射 HTTP 状态码。
     * <p>Maps an SPI exception to an HTTP status by its semantic kind.</p>
     *
     * @param e the SPI exception
     * @return the problem detail
     */
    @ExceptionHandler(SpiException.class)
    public ProblemDetail handleSpi(SpiException e) {
        HttpStatus status = switch (e.kind()) {
            case UNSUPPORTED -> HttpStatus.NOT_IMPLEMENTED;
            case INVALID -> HttpStatus.BAD_REQUEST;
            case FAILURE -> HttpStatus.BAD_GATEWAY;
        };
        if (status.is5xxServerError())
            log.error("Console SPI call failed: {}", status, e);
        return ProblemDetail.forStatusAndDetail(status, e.getMessage());
    }

    /**
     * 兜底处理未预期异常，记录完整日志并返回脱敏提示。
     * <p>Catches unexpected exceptions, logs the full stack trace, and returns a sanitized detail.</p>
     *
     * @param e the exception
     * @return the problem detail
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception e) {
        log.error("Console request failed unexpectedly", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }
}
