package com.aquaticmarket.repository;

import com.aquaticmarket.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    
    Product findByProductName(String productName); // 检查重名专用
    
    // 新增：排除软删除
    List<Product> findByRoleIdAndMarkAsDeletedFalse(Long roleId, Pageable pageable);

    // 排除软删除
    Product findByIdAndMarkAsDeletedFalse(Long productId);
    
    // 新增：排除软删除
    Page<Product> findByProductStatusAndMarkAsDeletedFalse(String productStatus, Pageable pageable);
}