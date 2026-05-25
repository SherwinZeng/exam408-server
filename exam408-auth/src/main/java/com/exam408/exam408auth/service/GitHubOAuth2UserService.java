package com.exam408.exam408auth.service;

import com.exam408.db.system.SystemRole;
import com.exam408.db.system.SystemUser;
import com.exam408.exam408auth.config.AuthDefaultConfig;
import com.exam408.exam408auth.mapper.SystemRoleMapper;
import com.exam408.exam408auth.mapper.SystemUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GitHubOAuth2UserService extends DefaultOAuth2UserService {
    private final SystemUserMapper systemUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final SystemRoleMapper systemRoleMapper;
    private final AuthDefaultConfig authDefaultConfig;


    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        Map<String, Object> attrs = oAuth2User.getAttributes();
        String githubId = String.valueOf(attrs.get("id"));
        String username = (String) attrs.get("login");
        String nickname = (String) attrs.get("name");
        String email = (String) attrs.get("email");
        String avatar = (String) attrs.get("avatar_url");
        log.info("GitHub 用户登录: username={}", username);
        SystemUser user = systemUserMapper.selectByGithubId(githubId);
        if (user == null) {
            user = createNewUser(githubId, username, nickname, email, avatar);
            createDefaultRole(user);
            log.info("GitHub 新用户注册: {} -> {}", username, githubId);
        } else {
            log.info("GitHub 老用户登录: {}", username);
        }
        return oAuth2User;
    }

    private SystemUser createNewUser(String githubId, String username,
                                     String nickname, String email, String avatar) {
        SystemUser user = new SystemUser();
        user.setId(githubId);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(authDefaultConfig.getPassword()));
        user.setNickname(nickname != null && !nickname.isEmpty() ? nickname : username);
        user.setEmail(email);
        user.setAvatar(avatar);
        user.setStatus(authDefaultConfig.getUserStatus());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        systemUserMapper.insert(user);
        return user;
    }

    private void createDefaultRole(SystemUser user) {
        SystemRole role = new SystemRole();
        role.setId(user.getId());
        role.setRoleCode(authDefaultConfig.getRoleCode());
        role.setRoleName(authDefaultConfig.getRoleName());
        role.setStatus(authDefaultConfig.getUserStatus());
        role.setCreateTime(user.getCreateTime());
        systemRoleMapper.insert(role);
    }
}
