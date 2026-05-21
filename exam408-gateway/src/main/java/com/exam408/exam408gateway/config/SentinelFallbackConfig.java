package com.exam408.exam408gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import com.exam408.exam408gateway.dto.GatewayResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;


/**
 * Sentinel 限流回调配置
 * 当请求被限流时，返回自定义的统一格式响应
 */
@Configuration
public class SentinelFallbackConfig {
    private final ObjectMapper objectMapper = new ObjectMapper();


    /**
     * 初始化方法，在 Spring 容器启动时自动执行
     * 设置 Sentinel 的限流回调处理器
     */
    @PostConstruct
    public void init() {

        // 创建限流回调处理器
        // exchange: 请求响应上下文，包含请求和响应信息
        // t: 限流触发的异常信息
        BlockRequestHandler handler = (exchange, t) -> {
            String traceId = MDC.get("traceId");
            if (traceId == null) {
                traceId = "";
            }

            // 构建统一的限流响应对象
            // 429 是 HTTP 状态码，表示"请求过多"
            GatewayResponse<Object> response = GatewayResponse.error(HttpStatus.TOO_MANY_REQUESTS.value(), "请求过于频繁，请稍后再试", traceId);

            // 返回处理后的响应
            return handleBlockedRequest(response);
        };

        // 将自定义处理器注册到 Sentinel 网关回调管理器
        GatewayCallbackManager.setBlockHandler(handler);
    }

    /**
     * 处理被限流的请求，返回统一的 JSON 格式响应
     *
     * @param response 统一响应对象
     * @return Mono<ServerResponse> 响应式响应对象
     */
    private Mono<ServerResponse> handleBlockedRequest(GatewayResponse<Object> response) {
        try {

            // 将响应对象序列化为 JSON 字节数组
            byte[] bytes = objectMapper.writeValueAsBytes(response);

            // 构建并返回响应
            return ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(bytes);
        } catch (Exception e) {
            // 序列化失败时的兜底响应
            return ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .bodyValue("Internal Error");
        }
    }
}