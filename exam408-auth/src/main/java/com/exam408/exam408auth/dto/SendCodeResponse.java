package com.exam408.exam408auth.dto;

import lombok.Data;

@Data
public class SendCodeResponse {
    private String account;
    private String accountType;
    private String maskedPhone;
    private Integer expireSeconds;
    private Integer resendSeconds;

    public static SendCodeResponse of(String account, String accountType, String phone) {
        SendCodeResponse resp = new SendCodeResponse();
        resp.setAccount(account);
        resp.setAccountType(accountType);
        resp.setMaskedPhone(maskPhone(phone));
        resp.setExpireSeconds(300);
        resp.setResendSeconds(60);
        return resp;
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 11) return phone;
        return phone.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
    }
}
