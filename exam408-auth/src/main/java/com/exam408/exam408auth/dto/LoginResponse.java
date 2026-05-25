package com.exam408.exam408auth.dto;

import lombok.Data;

@Data
public class LoginResponse {
    private String token;
    private String username;
    private String userId;
    private String roleName;
    private String roleCode;
    private String nickname;
    private String avatarUrl;

    public static LoginResponse of(String token, String username, String roleName, String userId,
                                   String roleCode, String nickname, String avatarUrl) {
        LoginResponse loginResponse = new LoginResponse();
        loginResponse.setToken(token);
        loginResponse.setUserId(userId);
        loginResponse.setRoleName(roleName);
        loginResponse.setRoleCode(roleCode);
        loginResponse.setAvatarUrl(avatarUrl);
        loginResponse.setUsername(username);
        loginResponse.setNickname(nickname);
        return loginResponse;
    }
}
