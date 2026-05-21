package com.exam408.exam408gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Component
public class TraceIdFilter implements GlobalFilter, Ordered {
    // 传递 traceId 的 HTTP 头名称
    private static final String TRACE_ID_HEADER = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 记录请求开始时间
        long startTime = System.currentTimeMillis();

        // 从请求头获取上游传递的 traceId
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);

        // 如果没有（说明是入口请求），则生成一个新的
        if (traceId == null || traceId.isEmpty()) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }

        // 将 traceId 放入 MDC，后续所有日志都会自动带上它
        MDC.put("traceId", traceId);

        // 构造新请求，把 traceId 添加到请求头，透传给下游服务
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(TRACE_ID_HEADER, traceId)
                .build();

        // 在响应头中也添加 traceId，方便客户端调试
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().set(TRACE_ID_HEADER, traceId);

        // 用修改后的请求重新封装 Exchange
        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(mutatedRequest)
                .build();


        // 继续执行过滤器链，请求完成后执行 doFinally
        String finalTraceId = traceId;
        return chain.filter(mutatedExchange)
                .doFinally(signalType -> {
                    // 计算请求耗时
                    long costTime = System.currentTimeMillis() - startTime;

                    // 获取客户端真实 IP
                    String ip = getClientIp(mutatedRequest);

                    // 打印访问日志：IP | 方法 路径 | 耗时 | 状态码 | traceId
                    log.info("ACCESS | {} | {} {} | {}ms | {} | {}",
                            ip,
                            mutatedRequest.getMethod(),
                            mutatedRequest.getURI().getPath(),
                            costTime,
                            response.getStatusCode(),
                            finalTraceId);

                    // 清理 MDC，防止线程复用导致 traceId 混乱
                    MDC.remove("traceId");
                });
    }

    // 获取客户端真实 IP（考虑代理场景）
    private String getClientIp(ServerHttpRequest request) {
        // 优先从 X-Forwarded-For 头获取（经过代理时）
        String ip = request.getHeaders().getFirst("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            // 备选：X-Real-IP 头
            ip = request.getHeaders().getFirst("X-Real-IP");
        }
        if (ip == null || ip.isEmpty()) {
            // 最后兜底：直接获取连接 IP
            ip = request.getRemoteAddress() != null ?
                    request.getRemoteAddress().getAddress().getHostAddress() : "unknown";
        }
        return ip;
    }

    @Override
    public int getOrder() {
        // 返回最小数字，确保最先执行，在 Gateway 处理之前就生成 traceId
        return -1000;
    }
}
