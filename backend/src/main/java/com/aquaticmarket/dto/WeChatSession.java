// 数据传输对象 ，用于API通信的数据封装：
// - 精简版数据结构，仅包含核心传输字段
// - 使用Lombok的 @Data 注解减少模板代码
// - 主要用于控制器与服务层之间的数据传递
// - 与模型类分离保证数据传输与业务逻辑解耦

package com.aquaticmarket.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class WeChatSession {
    @JsonProperty("session_key")
    private String sessionKey;
    @JsonProperty("openid")
    private String openId;
    private Integer errcode;
    private String errmsg;
}