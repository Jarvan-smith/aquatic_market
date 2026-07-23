package com.aquaticmarket.service.impl;

import com.aquaticmarket.entity.User;
import com.aquaticmarket.dto.UserDTO;
// import com.aquaticmarket.model.WeChatSession;
// import com.fasterxml.jackson.databind.JsonNode;
// import com.fasterxml.jackson.databind.ObjectMapper;
import com.aquaticmarket.repository.UserRepository;
import com.aquaticmarket.exception.*;
import com.aquaticmarket.service.UserService;

import io.micrometer.common.lang.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;



    @Override
    public User findByOpenId(String openId) {
        return userRepository.findByOpenId(openId)
                .orElse(null);
    }


    @Override
    public User createByOpenId(String openId) {
        try {
            User user = new User();
            user.setOpenId(openId);
            return userRepository.save(user);
        } catch (Exception e) {
            throw new BusinessException("Failed to create user with openId,message: " + e.getMessage());
        }
    }

    @Override
    public User updateByUser(User user) {
        int count = userRepository.countById(user.getId());
        if (count != 1){
            throw new RuntimeException ("The ID is incorrect ");
        }
        return userRepository.save(user);
    }

    @Override
    public User updateByUserDTOAndId(long Id, UserDTO UserDTO) {
        int count = userRepository.countById(Id);
        if (count != 1){
            throw new RuntimeException ("The ID is incorrect ");
        }
        try {
            User existingUser = userRepository.findById(Id)
                .orElseThrow(() -> new BusinessException("User not found with id: " + Id));
            existingUser.setPhoneNum(UserDTO.getPhoneNum());
            existingUser.setOpenId(UserDTO.getOpenId());
            existingUser.setLastLoginRole(UserDTO.getLastLoginRole());
            existingUser.setTotalMediaSize(UserDTO.getTotalMediaSize());
            existingUser.setMaxMediaSize(UserDTO.getMaxMediaSize());
            
            return userRepository.save(existingUser);
        } catch (Exception e) {
            throw new BusinessException("Failed to update user ,message: " + e.getMessage());
        }
    }


    @Override
    public User createByUserDTO(UserDTO UserDTO) {
        try {
            User user = new User();
            user.setPhoneNum(UserDTO.getPhoneNum());
            user.setOpenId(UserDTO.getOpenId());
            user.setLastLoginRole(UserDTO.getLastLoginRole());
            user.setMaxMediaSize(UserDTO.getMaxMediaSize());
            return userRepository.save(user);
        } catch (Exception e) {
            throw new BusinessException("Failed to create user ,message: " + e.getMessage());
        }
    }

    @Override
    public User findById(long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException("User not found with id: " + userId));
    }
}