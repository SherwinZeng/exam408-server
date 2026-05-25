package com.exam408.exam408auth.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "auth.default")
public class AuthDefaultConfig {

    private String roleCode = "USER";

    private String roleName = "用户";

    private String password = "Aa123456";

    private Integer userStatus = 1;
}
