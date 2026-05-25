package com.exam408.exam408auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "ronglian.sms")
public class RonglianSmsConfig {

    /** 容联云 Account SID */
    private String accId;

    /** 容联云 Auth Token */
    private String accToken;

    /** 容联云 App ID */
    private String appId;

    /** 短信模板ID */
    private String templateId;

    /** API域名 */
    private String serverUrl = "app.cloopen.com";

    /** API端口 */
    private String serverPort = "8883";
}