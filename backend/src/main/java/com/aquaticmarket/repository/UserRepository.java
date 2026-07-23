package com.aquaticmarket.repository;

import com.aquaticmarket.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;

// public interface UserRepository extends JpaRepository<User, Long>, UserRepository.CustomUpdate {
public interface UserRepository extends JpaRepository<User, Long> {
    @Query("SELECT u FROM User u  WHERE u.openId = :openId")
    Optional<User> findByOpenId(@Param("openId") @NonNull String openId);

    @Query("SELECT count(*) FROM User u  WHERE u.id = :id")
    public int countById(@Param("id") @NonNull long id);

}
