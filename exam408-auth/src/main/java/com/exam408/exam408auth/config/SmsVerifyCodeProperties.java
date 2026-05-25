package com.exam408.exam408auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "sms.verify")
public class SmsVerifyCodeProperties {
    private Integer codeExpireSeconds = 300;

    private Integer frequencyLimitSeconds = 60;

    private Integer dailyLimit = 30;
}