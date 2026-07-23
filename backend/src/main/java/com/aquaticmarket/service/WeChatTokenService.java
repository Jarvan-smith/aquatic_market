package com.aquaticmarket.service;

import com.aquaticmarket.entity.AccessTokenRecord;
import com.aquaticmarket.repository.AccessTokenRecordRepository;
import com.aquaticmarket.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class WeChatTokenService {

    private final UserRepository userRepository;
    private final AccessTokenRecordRepository accessTokenRecordRepository;


    public WeChatTokenService(UserRepository userRepository, 
                      AccessTokenRecordRepository accessTokenRecordRepository,
                      WeChatService weChatService) {
        this.userRepository = userRepository;
        this.accessTokenRecordRepository = accessTokenRecordRepository;
    }

    public String getWechatToken(String openId, long roleId) {
        

        var user = userRepository.findByOpenId(openId);
        boolean userExists = user.isPresent();
        
        AccessTokenRecord record = new AccessTokenRecord();
        record.setUserType(userExists ? "user" : "tourist");
        record.setOpenId(openId);
        record.setRoleId(userExists ? roleId : null);
        accessTokenRecordRepository.save(record);

        return WeChatService.getAccessToken();
    }
}