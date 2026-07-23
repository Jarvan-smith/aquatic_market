package com.aquaticmarket.repository;

import com.aquaticmarket.entity.Specification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.util.List;

@Transactional(propagation = Propagation.MANDATORY)
public interface SpecificationRepository extends JpaRepository<Specification, Long> {
   
    List<Specification> findByProductId(long productId);
    
    @Query("SELECT s FROM Specification s WHERE s.productId = :productId AND s.defaultSpec = true")
    Specification findByProductIdAndDefaultSpecIsTrue(@Param("productId") long productId);
    
    /**
     * 根据productId和字段名，获取属于此productId的此字段下所有不重复的值的列表
     * 支持的字段名：spe_par_1、spe_par_2、spe_par_3、spe_par_4、spe_par_5
     * @param productId 产品ID
     * @param fieldName 字段名
     * @return 不重复的值列表
     */
    @Query(value = "SELECT DISTINCT CASE WHEN :fieldName = 'spe_par_1' THEN spe_par_1 WHEN :fieldName = 'spe_par_2' THEN spe_par_2 WHEN :fieldName = 'spe_par_3' THEN spe_par_3 WHEN :fieldName = 'spe_par_4' THEN spe_par_4 WHEN :fieldName = 'spe_par_5' THEN spe_par_5 END FROM specifications WHERE product_id = :productId", nativeQuery = true)
    List<Object[]> findDistinctValuesByProductIdAndFieldName(@Param("productId") long productId, @Param("fieldName") String fieldName);

    int deleteByProductIdAndIdIn(Long productId, List<Long> idList);
    
    @Query("SELECT s.id FROM Specification s WHERE s.productId = :productId")
    List<Long> findIdListByProductId(@Param("productId") long productId);
}
