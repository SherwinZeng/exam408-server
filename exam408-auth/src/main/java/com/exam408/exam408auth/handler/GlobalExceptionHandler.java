package com.exam408.exam408auth.handler;

import com.exam408.exam408auth.exception.BusinessException;
import com.exam408.response.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseResult<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return switch (e.getCode()) {
            case 400 -> ResponseResult.badRequest(e.getMessage());
            case 404 -> ResponseResult.notFoundRequest(e.getMessage());
            case 429 -> ResponseResult.tooManyRequest(e.getMessage());
            default -> ResponseResult.errorRequest(e.getMessage());
        };
    }
}
