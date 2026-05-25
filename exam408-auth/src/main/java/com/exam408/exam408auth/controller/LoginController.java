package com.exam408.exam408auth.controller;

import com.exam408.exam408auth.dto.SendCodeRequest;
import com.exam408.exam408auth.dto.SendCodeResponse;
import com.exam408.exam408auth.service.SmsVerifyCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/login/api")
@RequiredArgsConstructor
public class LoginController {
    private final SmsVerifyCodeService smsVerifyCodeService;

    @PostMapping("/send-code")
    public Map<String, Object> sendCode(@RequestBody SendCodeRequest request) {
        log.info("收到发送验证码请求: account={}", request.getAccount());
        SendCodeResponse response = smsVerifyCodeService.sendCode(request.getAccount());
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "验证码发送成功");
        result.put("data", response);
        return result;
    }
}
