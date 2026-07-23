package com.aquaticmarket.repository;

import com.aquaticmarket.entity.MiddleLab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.util.List;
@Transactional(propagation = Propagation.MANDATORY)
public interface MiddleLabRepository extends JpaRepository<MiddleLab, Long> {
    
    // 根据产品ID查找规格标签信息
    MiddleLab findByProductId(Long productId);
    
    // 根据规格参数名称查找（可选）
    List<MiddleLab> findBySpePar1Name(String spePar1Name);
    List<MiddleLab> findBySpePar2Name(String spePar2Name);
    List<MiddleLab> findBySpePar3Name(String spePar3Name);
    List<MiddleLab> findBySpePar4Name(String spePar4Name);
    List<MiddleLab> findBySpePar5Name(String spePar5Name);
    
    // 删除指定产品的规格标签信息
    void deleteByProductId(Long productId);
}