package com.exam408.exam408gateway.config;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Validated
@Component
@RefreshScope
@ConfigurationProperties(prefix = "ip.filter")
public class IpFilterProperties {
    @Builder.Default
    private List<String> whitelist = new ArrayList<>();

    @Builder.Default
    private List<String> blacklist = new ArrayList<>();

    @Builder.Default
    @NotNull(message = "enabled 不能为 null")
    private Boolean enabled = true;

    @Builder.Default
    @NotNull(message = "whitelistEnabled 不能为 null")
    private Boolean whitelistEnabled = false;
}
