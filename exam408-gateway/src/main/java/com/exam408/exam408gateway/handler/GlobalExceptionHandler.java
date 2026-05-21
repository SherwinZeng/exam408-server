package com.exam408.exam408gateway.handler;

import com.exam408.exam408gateway.dto.GatewayResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;


/**
 * 全局异常处理器
 * 统一处理网关层所有未捕获的异常，返回标准 JSON 格式响应
 */
@Component
@Order(-1)
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 处理异常的入口方法
     *
     * @param exchange 请求响应上下文，封装了 request 和 response
     * @param ex       捕获到的异常对象
     * @return Mono<Void> 响应式编程的异步返回结果
     */
    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {

        // 获取响应对象
        ServerHttpResponse response = exchange.getResponse();

        // 如果响应已经提交（已经开始返回数据），则直接抛出异常，不再重复处理
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        // 设置响应类型为 JSON
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        // 根据异常类型设置返回的状态码和错误信息
        int code;
        String message;
        if (ex instanceof RuntimeException) {
            // 运行时异常：使用异常中的错误信息
            code = 500;
            message = ex.getMessage();
        } else {
            // 其他异常：返回通用错误信息
            code = 500;
            message = "系统繁忙，请稍后再试";
        }

        // 从 MDC 中获取当前请求的 traceId（全链路追踪ID）
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = "";
        }

        // 构建统一的错误响应对象
        GatewayResponse<Object> errorResponse = GatewayResponse.error(code, message, traceId);
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(errorResponse);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            response.setStatusCode(HttpStatus.valueOf(code));
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            return Mono.error(e);
        }
    }
}
