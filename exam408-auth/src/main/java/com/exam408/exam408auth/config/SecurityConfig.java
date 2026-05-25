package com.exam408.exam408auth.config;

import com.exam408.exam408auth.handler.GitHubLoginSuccessHandler;
import com.exam408.exam408auth.service.GitHubOAuth2UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final GitHubLoginSuccessHandler gitHubLoginSuccessHandler;
    private final GitHubOAuth2UserService gitHubOAuth2UserService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth ->
                        auth.requestMatchers("/oauth/**", "/oauth2/**", "/login/**")
                                .permitAll().anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2.userInfoEndpoint(endpoint -> endpoint.userService(gitHubOAuth2UserService))
                        .successHandler(gitHubLoginSuccessHandler));
        return http.build();
    }
}
