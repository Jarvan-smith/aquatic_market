package com.aquaticmarket.repository;

import com.aquaticmarket.entity.ProductDetailImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Transactional(propagation = Propagation.MANDATORY)
public interface ProductDetailImageRepository extends JpaRepository<ProductDetailImage, Long> {
    List<ProductDetailImage> findByProductIdOrderBySortIndexAsc(Long productId);
    
    @Query("SELECT pdi.sortIndex, pdi.imageUrl FROM ProductDetailImage pdi WHERE pdi.productId = :productId ORDER BY pdi.sortIndex")
    List<Object[]> findSortIndexAndImageUrlByProductIdOrderBySortIndexAsc(@Param("productId") long productId);

    @Query("select i.sortIndex from ProductDetailImage i where i.productId = :productId order by i.sortIndex asc")
    List<Integer> findSortIndexListByProductId(@Param("productId") Long productId);

    @Query("select i.mediaId from ProductDetailImage i where i.productId = :productId order by i.id asc")
    List<Long> findMediaIdListByProductId(@Param("productId")long ProductId);

    @Query("select i from ProductDetailImage i where i.mediaId = :mediaId")
    Optional<ProductDetailImage> findByMediaId(@Param("mediaId") Long mediaId);

    @Query(value = "SELECT * FROM product_detail_image WHERE product_id = :productId AND sort_index = :sortIndex", nativeQuery = true)
    Optional<ProductDetailImage> findByProductIdAndSortIndex(@Param("productId") Long productId, @Param("sortIndex") Integer sortIndex);
}