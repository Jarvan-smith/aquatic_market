package com.aquaticmarket.service;

import com.aquaticmarket.dto.UserDTO;
import com.aquaticmarket.entity.User;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(propagation = Propagation.MANDATORY)
public interface UserService {
    User createByUserDTO(UserDTO UserDTO);
    User createByOpenId(String openId);
    User updateByUserDTOAndId(long userId , UserDTO UserDTO);
    User updateByUser( User UserEntity);
    User findByOpenId(String openId);
    User findById(long userId);
}