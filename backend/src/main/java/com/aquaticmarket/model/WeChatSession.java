// 持久化模型类 ，用于系统内部业务逻辑处理的会话实体：

// - 实现 Serializable 接口支持Redis存储
// - 包含 serialVersionUID 确保反序列化兼容性
// - 提供完整的字段映射（openId/sessionKey/unionId等）及 toString() 方法
// - 主要用于服务层业务逻辑处理和数据持久化
package com.aquaticmarket.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeChatSession implements Serializable {
    private static final long serialVersionUID = 20250712L;
    
    @JsonProperty("openid")
    private String openId;
    
    @JsonProperty("session_key")
    private String sessionKey;
    
    @JsonProperty("unionid")
    private String unionId;

    // 有效期（单位秒）
    @JsonProperty("expires_in")
    private Integer expiresIn;

    // 错误代码
    @JsonProperty("errcode")
    private Integer errCode;

    // 错误信息
    @JsonProperty("errmsg")
    private String errMsg;

    // 省略getter/setter

    @Override
    public String toString() {
        return "WeChatSession{" +
                "openId='" + openId + '\'' +
                ", sessionKey='" + sessionKey + '\'' +
                ", unionId='" + unionId + '\'' +
                ", expiresIn=" + expiresIn +
                '}';
    }
}
