package com.exam408.exam408gateway.filter;

import com.exam408.exam408gateway.config.IpFilterProperties;
import com.exam408.exam408gateway.dto.GatewayResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class IpBlacklistFilter implements GlobalFilter, Ordered {

    private final IpFilterProperties ipFilterProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 检查是否启用IP过滤功能
        if (!ipFilterProperties.getEnabled()) {
            log.debug("IP filter is disabled, skipping IP check");
            return chain.filter(exchange);     // 直接放行，继续执行后续过滤器
        }

        // 获取客户端真实IP地址
        String clientIp = getClientIp(exchange);
        log.info("Processing request from IP: {}", clientIp);

        // 白名单模式检查（优先级最高）
        if (ipFilterProperties.getWhitelistEnabled()) {
            List<String> whitelist = ipFilterProperties.getWhitelist();

            // 检查白名单是否为空
            if (whitelist == null || whitelist.isEmpty()) {
                log.error("Whitelist mode enabled but whitelist is empty, denying all requests");
                return forbidden(exchange, "白名单模式已启用但未配置白名单，请联系管理员");
            }

            // 检查客户端IP是否在白名单中
            if (!isIpInList(clientIp, whitelist)) {
                log.warn("IP {} is NOT in whitelist, access denied", clientIp);
                return forbidden(exchange, "IP不在白名单中，访问被拒绝");
            }

            log.info("IP {} is in whitelist, access granted", clientIp);
            return chain.filter(exchange);  // 白名单匹配成功，放行
        }

        List<String> blacklist = ipFilterProperties.getBlacklist();
        if (blacklist != null && isIpInList(clientIp, blacklist)) {
            log.warn("IP {} is in blacklist, access denied", clientIp);
            return forbidden(exchange, "IP已被禁止访问，请联系管理员");
        }

        // IP不在任何限制列表中，放行
        log.debug("IP {} access granted (not in blacklist)", clientIp);
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -900;
    }

    /**
     * 检查IP是否在指定的IP列表中
     * 支持两种匹配模式：
     * 1. 精确匹配：192.168.1.100
     * 2. CIDR网段匹配：192.168.1.0/24（匹配192.168.1.1-192.168.1.254）
     *
     * @param ip 客户端IP地址
     * @param ipList IP列表（可包含CIDR格式）
     * @return true-在列表中，false-不在列表中
     */
    private boolean isIpInList(String ip, List<String> ipList) {
        for (String item : ipList) {
            // 检查是否为CIDR格式（包含斜杠）
            if (item.contains("/")) {
                // CIDR网段匹配
                if (isIpInCidr(ip, item)) {
                    log.debug("IP {} matches CIDR {}", ip, item);
                    return true;
                }
            } else {
                // 精确匹配
                if (item.equals(ip)) {
                    log.debug("IP {} exactly matches {}", ip, item);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 检查IP是否在指定的CIDR网段内
     * 示例：
     * - 192.168.1.100 是否在 192.168.1.0/24 内 → true
     * - 192.168.2.100 是否在 192.168.1.0/24 内 → false
     *
     * @param ip 客户端IP地址
     * @param cidr CIDR格式的网段（如：192.168.1.0/24）
     * @return true-在网段内，false-不在网段内
     */
    private boolean isIpInCidr(String ip, String cidr) {
        try {
            // 解析CIDR格式：分隔网络地址和前缀长度
            String[] parts = cidr.split("/");
            String networkAddress = parts[0];  // 网络地址，如：192.168.1.0
            int prefixLength = Integer.parseInt(parts[1]);  // 前缀长度，如：24

            // 将IP地址和网络地址转换为字节数组
            InetAddress ipAddr = InetAddress.getByName(ip);
            InetAddress networkAddr = InetAddress.getByName(networkAddress);

            byte[] ipBytes = ipAddr.getAddress();
            byte[] networkBytes = networkAddr.getAddress();

            // 确保IP地址类型一致（都是IPv4或都是IPv6）
            if (ipBytes.length != networkBytes.length) {
                log.warn("IP address type mismatch: {} vs {}", ip, cidr);
                return false;
            }

            // 计算需要完整匹配的字节数（前缀长度除以8）
            int maskBytes = prefixLength / 8;
            // 计算剩余需要部分匹配的位数（前缀长度模8）
            int remainingBits = prefixLength % 8;
            // 创建掩码字节（例如：前3位为1，后5位为0）
            byte mask = (byte) (0xFF << (8 - remainingBits));

            // 检查完整字节是否匹配
            for (int i = 0; i < maskBytes; i++) {
                if (ipBytes[i] != networkBytes[i]) {
                    return false;
                }
            }

            // 检查剩余位是否匹配
            if (remainingBits > 0) {
                if ((ipBytes[maskBytes] & mask) != (networkBytes[maskBytes] & mask)) {
                    return false;
                }
            }

            return true;
        } catch (UnknownHostException e) {
            log.error("Error parsing IP or CIDR: IP={}, CIDR={}", ip, cidr, e);
            return false;
        }
    }

    /**
     * 从请求中获取客户端真实IP地址
     * 处理场景：
     * 1. 直接访问：从RemoteAddress获取
     * 2. 经过代理/负载均衡：从X-Forwarded-For等请求头获取真实IP
     * 3. 多层代理：X-Forwarded-For会包含多个IP，取第一个（最原始的客户端IP）
     *
     * 请求头优先级（按顺序尝试）：
     * - X-Forwarded-For：标准代理头，最常用
     * - X-Real-IP：Nginx常用
     * - Proxy-Client-IP：Apache/Squid代理
     * - WL-Proxy-Client-IP：WebLogic
     * - HTTP_CLIENT_IP：某些代理服务器
     * - HTTP_X_FORWARDED_FOR：Apache格式
     *
     * @param exchange 请求上下文
     * @return 客户端真实IP地址，获取失败返回"unknown"
     */
    private String getClientIp(ServerWebExchange exchange) {
        // 定义需要尝试的请求头列表（按优先级排序）
        String[] headers = {
                "X-Forwarded-For",      // 标准代理头，格式：client, proxy1, proxy2
                "X-Real-IP",            // Nginx真实IP头
                "Proxy-Client-IP",      // Apache/Squid代理
                "WL-Proxy-Client-IP",   // WebLogic
                "HTTP_CLIENT_IP",       // 某些代理服务器
                "HTTP_X_FORWARDED_FOR"  // Apache格式
        };

        for (String header : headers) {
            String ip = exchange.getRequest().getHeaders().getFirst(header);

            // 检查IP是否有效
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For可能包含多个IP（格式：client, proxy1, proxy2）
                // 取第一个IP，即最原始的客户端IP
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                log.debug("Extracted client IP from header '{}': {}", header, ip);
                return ip;
            }
        }

        // 如果所有请求头都没有，从远程连接地址获取（直接连接的情况）
        String ip = exchange.getRequest().getRemoteAddress() != null ?
                exchange.getRequest().getRemoteAddress().getAddress().getHostAddress() : "unknown";
        log.debug("Extracted client IP from remote address: {}", ip);
        return ip;
    }

    /**
     * 返回拒绝访问的响应（HTTP 403 Forbidden）
     *
     * @param exchange 请求上下文
     * @param message 拒绝原因（会返回给客户端）
     * @return Mono<Void> 响应结果
     */
    private Mono<Void> forbidden(ServerWebExchange exchange, String message) {
        // 构建统一的错误响应格式
        GatewayResponse<Object> response = GatewayResponse.error(403, message);

        try {
            // 将响应对象序列化为JSON字节数组
            byte[] bytes = objectMapper.writeValueAsBytes(response);
            // 包装为Spring WebFlux的DataBuffer
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);

            // 设置响应头
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            // 设置HTTP状态码为403 Forbidden
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);

            // 返回响应
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (Exception e) {
            // 序列化失败，记录错误日志
            log.error("Error writing forbidden response for IP: {}",
                    getClientIp(exchange), e);
            return Mono.error(e);
        }
    }
}
