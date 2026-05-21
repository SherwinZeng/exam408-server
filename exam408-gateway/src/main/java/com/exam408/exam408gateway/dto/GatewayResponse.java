package com.exam408.exam408gateway.dto;

import lombok.Data;

@Data
public class GatewayResponse<T> {
    private int code;
    private String message;
    private T data;
    private String traceId;
    private long timestamp;

    public static <T> GatewayResponse<T> success(T data) {
        GatewayResponse<T> response = new GatewayResponse<>();
        response.setCode(200);
        response.setMessage("success");
        response.setData(data);
        response.setTimestamp(System.currentTimeMillis());
        return response;
    }

    public static <T> GatewayResponse<T> success(String message, T data) {
        GatewayResponse<T> response = new GatewayResponse<>();
        response.setCode(200);
        response.setMessage(message);
        response.setData(data);
        response.setTimestamp(System.currentTimeMillis());
        return response;
    }

    public static <T> GatewayResponse<T> error(int code, String message) {
        GatewayResponse<T> response = new GatewayResponse<>();
        response.setCode(code);
        response.setMessage(message);
        response.setTimestamp(System.currentTimeMillis());
        return response;
    }

    public static <T> GatewayResponse<T> error(int code, String message, String traceId) {
        GatewayResponse<T> response = new GatewayResponse<>();
        response.setCode(code);
        response.setMessage(message);
        response.setTraceId(traceId);
        response.setTimestamp(System.currentTimeMillis());
        return response;
    }
}
