package com.zincoid.nullbot.console.exception;

import com.zincoid.nullbot.platform.exception.NullBotException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 统一处理控制台接口异常，标准 MVC 异常交给 Spring Boot。
 * <p>Handles console API errors and leaves standard MVC exceptions to Spring Boot.</p>
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.zincoid.nullbot.console.controller")
public class ConsoleExceptionHandler {

    /**
     * 根据异常类型确定 HTTP 状态并返回异常消息。
     * <p>Maps the exception to an HTTP status and returns its message as the problem detail.</p>
     *
     * @param e the exception
     * @return the problem detail
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handle(Exception e) {
        HttpStatus status = switch (e) {
            case ConsoleException ce -> ce.getStatus();
            case NullBotException _ -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (status.is5xxServerError())
            log.error("Console request failed: {}", status, e);
        return ProblemDetail.forStatusAndDetail(status, e.getMessage());
    }
}
