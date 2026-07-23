package com.aquaticmarket.repository;

import com.aquaticmarket.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.List;


@Transactional(propagation = Propagation.MANDATORY)
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    // 根据appid查询user实例
    User findByAppId(String appId);
    User findByPhoneNum(String phoneNum);
}
