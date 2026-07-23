package com.aquaticmarket.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@SpringBootTest
public class RedisTest {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    /**
     * 测试查询Redis中所有索引键值对
     */
    @Test
    public void testQueryAllRedisKeyValues() {
        System.out.println("开始查询Redis中的所有键值对...");

        // 扫描所有键
        Set<String> keys = redisTemplate.keys("*") != null ?
                redisTemplate.keys("*").stream()
                        .collect(Collectors.toCollection(HashSet::new)) :
                new HashSet<>();

        if (keys.isEmpty()) {
            System.out.println("Redis中没有找到任何键值对");
            return;
        }

        System.out.println("找到 " + keys.size() + " 个键值对:");
        // 遍历键并打印值
        for (String key : keys) {
            String value = redisTemplate.opsForValue().get(key);
            System.out.println("键: " + key + ", 值: " + value);
        }
    }
}