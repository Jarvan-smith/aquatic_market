package com.aquaticmarket.repository;

import com.aquaticmarket.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    
    /**
     * 根据roleId和isReceivingAddress=true查询收货地址列表
     */
    @Query("SELECT a FROM Address a WHERE a.roleId = :roleId AND a.isReceivingAddress = true")
    List<Address> findReceivingAddressesByRoleId(@Param("roleId") @NonNull Long roleId);
    
    /**
     * 根据roleId和isReceivingAddress=false查询发货地址列表
     */
    @Query("SELECT a FROM Address a WHERE a.roleId = :roleId AND a.isReceivingAddress = false")
    List<Address> findShippingAddressesByRoleId(@Param("roleId") @NonNull Long roleId);
    
    /**
     * 根据roleId和isReceivingAddress=false和isDefault=true查询默认发货地址
     */
    @Query("SELECT a FROM Address a WHERE a.roleId = :roleId AND a.isReceivingAddress = false AND a.isDefault = true")
    Optional<Address> findDefaultShippingAddressByRoleId(@Param("roleId") @NonNull Long roleId);
    
    /**
     * 根据roleId查询该角色的所有地址
     */
    @Query("SELECT a FROM Address a WHERE a.roleId = :roleId")
    List<Address> findAllByRoleId(@Param("roleId") @NonNull Long roleId);
    
    
    /**
     * 根据id查询地址
     */
    @Query("SELECT a FROM Address a WHERE a.id = :id")
    Optional<Address> findById(@Param("id") @NonNull Long id);
}