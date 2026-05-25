package com.exam408.exam408auth.service;

import com.exam408.db.system.SystemUser;
import com.exam408.exam408auth.config.SmsVerifyCodeProperties;
import com.exam408.exam408auth.dto.SendCodeResponse;
import com.exam408.exam408auth.exception.BusinessException;
import com.exam408.exam408auth.mapper.SystemUserMapper;
import com.exam408.response.BaseResponseCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

import static com.exam408.exam408auth.dto.SendCodeResponse.maskPhone;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmsVerifyCodeService {

    private final SystemUserMapper systemUserMapper;
    private final RonglianSmsService smsService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SmsVerifyCodeProperties smsProperties;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Transactional
    public SendCodeResponse sendCode(String account) {
        AccountInfo accountInfo = findUserByAccount(account);
        if (accountInfo.getUser() == null) {
            throw new BusinessException(BaseResponseCode.NOTFOUND, "账号不存在");
        }
        SystemUser user = accountInfo.getUser();
        String accountType = accountInfo.getType();
        String phone = user.getPhone();
        if (phone == null || phone.isEmpty()) {
            throw new BusinessException(BaseResponseCode.BADREQUEST, "该账号未绑定手机号，请先绑定手机号");
        }
        checkFrequency(account);
        checkDailyLimit(phone);
        String code = generateCode();
        boolean sent = smsService.sendVerifyCode(phone, code, smsProperties.getCodeExpireSeconds() / 60);
        if (!sent) {
            throw new BusinessException(BaseResponseCode.ERROR, "短信发送失败，请稍后重试");
        }
        incrementDailyCount(phone);
        storeCode(account, code);
        log.info("短信验证码已发送: account={}, accountType={}, phone={}, code={}",
                account, accountType, maskPhone(phone), code);
        return SendCodeResponse.of(account, accountType, phone);
    }

    public boolean verifyCode(String account, String code) {
        if (account == null || code == null) {
            throw new BusinessException(BaseResponseCode.BADREQUEST, "账号和验证码不能为空");
        }
        String codeKey = "sms:code:" + account;
        String savedCode = (String) redisTemplate.opsForValue().get(codeKey);
        if (savedCode == null) {
            throw new BusinessException(BaseResponseCode.BADREQUEST, "验证码已过期，请重新获取");
        }
        if (!savedCode.equals(code)) {
            throw new BusinessException(BaseResponseCode.BADREQUEST, "验证码错误");
        }
        redisTemplate.delete(codeKey);
        return true;
    }

    private void checkFrequency(String account) {
        String frequencyKey = "sms:frequency:" + account;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(frequencyKey))) {
            Long ttl = redisTemplate.getExpire(frequencyKey, TimeUnit.SECONDS);
            throw new BusinessException(BaseResponseCode.TOO_MANY_REQUESTS, "请勿频繁发送，请" + ttl + "秒后重试");
        }

        redisTemplate.opsForValue().set(frequencyKey, "1", smsProperties.getFrequencyLimitSeconds(), TimeUnit.SECONDS);
    }

    private void checkDailyLimit(String phone) {
        String dailyKey = "sms:daily:" + phone;
        Object countObj = redisTemplate.opsForValue().get(dailyKey);
        int count = 0;
        if (countObj != null) {
            count = Integer.parseInt(countObj.toString());
        }
        if (count >= smsProperties.getDailyLimit()) {
            long secondsUntilMidnight = getSecondsUntilMidnight();
            int hours = (int) (secondsUntilMidnight / 3600);
            int minutes = (int) ((secondsUntilMidnight % 3600) / 60);
            throw new BusinessException(BaseResponseCode.TOO_MANY_REQUESTS,
                    String.format("今日验证码发送次数已达上限，请在%d小时%d分钟后重试", hours, minutes));
        }
    }

    private void incrementDailyCount(String phone) {
        String dailyKey = "sms:daily:" + phone;
        Long count = redisTemplate.opsForValue().increment(dailyKey);
        if (count != null && count == 1) {
            long secondsUntilMidnight = getSecondsUntilMidnight();
            redisTemplate.expire(dailyKey, secondsUntilMidnight, TimeUnit.SECONDS);
        }
    }

    private long getSecondsUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().atStartOfDay().plusDays(1);
        return Duration.between(now, midnight).getSeconds();
    }

    private int getCurrentDailyCount(String phone) {
        String dailyKey = "sms:daily:" + phone;
        Object countObj = redisTemplate.opsForValue().get(dailyKey);
        if (countObj != null) {
            return Integer.parseInt(countObj.toString());
        }
        return 0;
    }

    private void storeCode(String account, String code) {
        String codeKey = "sms:code:" + account;
        redisTemplate.opsForValue().set(codeKey, code, smsProperties.getCodeExpireSeconds(), TimeUnit.SECONDS);
    }

    private String generateCode() {
        return String.format("%04d", SECURE_RANDOM.nextInt(9999));
    }

    private AccountInfo findUserByAccount(String account) {
        String type = detectAccountType(account);
        SystemUser user = null;
        if ("phone".equals(type)) {
            user = systemUserMapper.selectByPhone(account);
        } else if ("email".equals(type)) {
            user = systemUserMapper.selectByEmail(account);
        }
        AccountInfo info = new AccountInfo();
        info.setUser(user);
        info.setType(type);
        return info;
    }

    private String detectAccountType(String account) {
        if (account.matches("^1[3-9]\\d{9}$")) {
            return "phone";
        }
        if (account.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
            return "email";
        }
        throw new BusinessException(400, "请输入正确的手机号或邮箱");
    }

    @lombok.Data
    private static class AccountInfo {
        private SystemUser user;
        private String type;
    }
}