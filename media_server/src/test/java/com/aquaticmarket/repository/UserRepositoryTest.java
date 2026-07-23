package com.aquaticmarket.repository;

import com.aquaticmarket.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    /**
     * 测试根据appid查询user实例
     */
    @Test
    public void testFindByAppId() {

        String testAppId = "sssaasasaAquat526arketSecretKeyForJWTTokenSigning2023";
        
        System.out.println("开始根据appid查询用户...");
        User user = userRepository.findByAppId(testAppId);

        System.out.println("查询结果: " + (user != null ? "找到用户" : "未找到用户"));
        System.out.println("appid: " + user.getAppId());
    }
}