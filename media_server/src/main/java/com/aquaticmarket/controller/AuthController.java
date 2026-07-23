package com.aquaticmarket.controller;



import com.aquaticmarket.service.RedisService;
import com.aquaticmarket.repository.*;
import com.aquaticmarket.entity.User;
import com.aquaticmarket.util.*;
import com.aquaticmarket.dto.LoginResponse;
import com.aquaticmarket.dto.LoginRequest;
import com.aquaticmarket.converter.BuildResponse;

import lombok.RequiredArgsConstructor;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import java.util.Map;


@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {
    private final RedisService redisService;
    private final UserRepository userRepository;
    private final BuildResponse buildResponse;
    private final MediaFileRepository mediaFileRepository;
    
    @Autowired
    private final JwtTokenUtil jwtTokenUtil;
    /**           
     * 微信登录接口
     * @param code 微信登录code
     * @return 登录响应
     */
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/Login")
    public ResponseEntity<Map<String, Object>> Login(@RequestBody @NotNull LoginRequest loginRequest
        ) {
        String appId = loginRequest.getAppId();
        log.debug("appId:{}", appId);
        User user = userRepository.findByAppId(appId);
        if(user == null) {
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("appid invalid");
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        // 省略重新产生appid的代码
        // 此处假设已缴费
        boolean Delivered = true;
        if (Delivered) {
            String publicToken = jwtTokenUtil.generatePublicToken(appId);
            String Key = AESUtil.encrypt(appId);
            // 存储
            redisService.storeAppIdByPublicToken(publicToken, appId, 35l);
            // 存储键appid值userid
            redisService.storeUserIdByAppId(appId, Long.toString(user.getId()), 3600*24*35l);
            log.debug("store redis complete");
            // 存储键userid值totalsize
            long totalSize = mediaFileRepository.sumFileSizeByUserId(user.getId()) !=null? mediaFileRepository.sumFileSizeByUserId(user.getId()):0;
            redisService.storeTotalSizeByUserId(user.getId(), totalSize, 3600*24*35l);
            // 应答
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setCode(200);
            newlResponse.setKey(Key);
            newlResponse.setPuToken(publicToken);
            log.debug("newlResponse："+newlResponse);
            
            ResponseEntity res = ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
            log.debug("res:"+res);
            return res;
        }
        else {
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("never Delivered");
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
    }
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/GetPrivate")
    public ResponseEntity<Map<String, Object>> GetPrivate(@RequestBody @NotNull LoginRequest loginRequest
        ){
        String Key = loginRequest.getKey();
        String AppId = AESUtil.decrypt(Key);
        log.debug("decryptedAppId:"+AppId);
        String userid = redisService.getUserIdByAppId(AppId);
        if(userid == null ) {
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("key invalid");
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        String privateToken = jwtTokenUtil.generatePrivateToken(AppId);
        // 存储privateToken
        redisService.storeKeyByPrivateToken(privateToken, Key, 60l);
        LoginResponse newlResponse = new LoginResponse();
            newlResponse.setCode(200);
            newlResponse.setPrToken(privateToken);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
    }
}
