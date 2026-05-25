package com.exam408.exam408auth.handler;

import com.exam408.db.system.SystemRole;
import com.exam408.db.system.SystemUser;
import com.exam408.exam408auth.mapper.SystemRoleMapper;
import com.exam408.exam408auth.mapper.SystemUserMapper;
import com.exam408.exam408auth.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubLoginSuccessHandler implements AuthenticationSuccessHandler {
    private final JwtUtil jwtUtil;
    private final SystemUserMapper systemUserMapper;
    private final SystemRoleMapper systemRoleMapper;

    @Value("${frontend.url:http://localhost:5173/#}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        Integer githubIdInt = oAuth2User.getAttribute("id");
        String githubId = String.valueOf(githubIdInt);
        String username = oAuth2User.getAttribute("login");
        String nickname = oAuth2User.getAttribute("name");
        String avatar = oAuth2User.getAttribute("avatar_url");
        SystemUser user = systemUserMapper.selectByGithubId(githubId);
        SystemRole role = systemRoleMapper.selectByUserId(user.getId());
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), role.getRoleName(), role.getRoleCode());
        String redirectUrl = String.format("%s/oauth2/redirect?token=%s&userId=%s&username=%s&nickname=%s&avatar=%s&roleName=%s&roleCode=%s",
                frontendUrl,
                token,
                user.getId(),
                username,
                nickname != null ? nickname : username,
                avatar != null ? avatar : "",
                role.getRoleName(),
                role.getRoleCode()
        );
        log.info("登录成功------> id: {}, username: {} ,roleId: {}, roleName: {}",
                user.getId(), user.getUsername(), role.getRoleName(), role.getRoleCode());
        response.sendRedirect(redirectUrl);
    }
}
