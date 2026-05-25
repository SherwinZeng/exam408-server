package com.exam408.exam408auth.service;

import com.cloopen.rest.sdk.CCPRestSmsSDK;
import com.exam408.exam408auth.config.RonglianSmsConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;

import static com.exam408.exam408auth.dto.SendCodeResponse.maskPhone;

@Slf4j
@Service
@RequiredArgsConstructor
public class RonglianSmsService {

    private final RonglianSmsConfig smsConfig;

    public boolean sendVerifyCode(String phone, String code, int expireMinutes) {
        try {
            CCPRestSmsSDK sdk = new CCPRestSmsSDK();
            sdk.init(smsConfig.getServerUrl(), smsConfig.getServerPort());
            sdk.setAccount(smsConfig.getAccId(), smsConfig.getAccToken());
            sdk.setAppId(smsConfig.getAppId());

            HashMap<String, Object> result = sdk.sendTemplateSMS(
                    phone,
                    smsConfig.getTemplateId(),
                    new String[]{
                            code,
                            String.valueOf(expireMinutes)
                    }
            );
            String statusCode = (String) result.get("statusCode");
            if ("000000".equals(statusCode)) {
                log.info("短信发送成功 -> 手机号：{}", maskPhone(phone));
                return true;
            } else {
                String statusMsg = (String) result.get("statusMsg");
                log.error("短信发送失败 -> 手机号：{}，状态码：{}，错误信息：{}",
                        maskPhone(phone), statusCode, statusMsg);
                return false;
            }

        } catch (Exception e) {
            log.error("短信发送异常 -> 手机号：{}，错误：{}", maskPhone(phone), e.getMessage(), e);
            return false;
        }
    }
}