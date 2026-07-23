package com.aquaticmarket.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 微信手机号验证接口响应DTO
 * 封装微信服务端返回的手机号信息
 */
public class WeChatPhoneResponse {
    private int errcode;
    private String errmsg;
    private PhoneInfo phone_info;

    // Getters and Setters
    public int getErrcode() { return errcode; }
    public void setErrcode(int errcode) { this.errcode = errcode; }
    public String getErrmsg() { return errmsg; }
    public void setErrmsg(String errmsg) { this.errmsg = errmsg; }
    public PhoneInfo getPhone_info() { return phone_info; }
    public void setPhone_info(PhoneInfo phone_info) { this.phone_info = phone_info; }

    /**
     * 手机号信息内部类
     */
    public static class PhoneInfo {
        @JsonProperty("phoneNumber")
        private String phoneNumber;
        @JsonProperty("purePhoneNumber")
        private String purePhoneNumber;
        @JsonProperty("countryCode")
        private String countryCode;
        private Watermark watermark;

        // Getters and Setters
        public String getPhoneNumber() { return phoneNumber; }
        public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
        public String getPurePhoneNumber() { return purePhoneNumber; }
        public void setPurePhoneNumber(String purePhoneNumber) { this.purePhoneNumber = purePhoneNumber; }
        public String getCountryCode() { return countryCode; }
        public void setCountryCode(String countryCode) { this.countryCode = countryCode; }
        public Watermark getWatermark() { return watermark; }
        public void setWatermark(Watermark watermark) { this.watermark = watermark; }
    }

    /**
     * 水印信息内部类
     */
    public static class Watermark {
        private long timestamp;
        private String appid;

        // Getters and Setters
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
        public String getAppid() { return appid; }
        public void setAppid(String appid) { this.appid = appid; }
    }
}