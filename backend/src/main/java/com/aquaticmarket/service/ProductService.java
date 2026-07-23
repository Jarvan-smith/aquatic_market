package com.aquaticmarket.service;

import com.aquaticmarket.dto.ProductSimpleDTO;
import com.aquaticmarket.dto.SearchProductDTO;
import com.aquaticmarket.dto.ProductDetailDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Map;

public interface ProductService {
    
    /**
     * 根据角色ID查询商品简要信息列表
     * @param roleId 角色ID
     * @return 商品简要信息列表
     */
    List<ProductSimpleDTO> findProductSimpleDTOsByRoleId(Long roleId, Pageable pageable);
    
    /**
     * 根据产品状态分页查询商品简要信息列表
     * @param productStatus 产品状态
     * @param pageable 分页参数
     * @return 商品简要信息分页结果
     */
    Page<ProductSimpleDTO> findProductSimpleDTOsByProductStatus(String productStatus, Pageable pageable);
    
    /**
     * 根据商品ID查询商品详细信息
     * @param productId 商品ID
     * @return 商品详细信息DTO
     */
    ProductDetailDTO getProductDetailDTOById(Long productId);

    /**
     * 根据商品ID查询商品详细信息
     * @param productId 商品ID
     * @return 商品详细信息DTO
     */
    SearchProductDTO getSearchProductDTOById(Long productId);

    public Map<String, Object> createSearchData (Long productId);

    public Map<String, Object> deleteSearchData(Long productId);

    public Map<String, Object> updateSearchData (Long productId);

    public Map<String, Object> searchProductData(String keyWords, String sortType, String detailType, String productType, String roleId, String roletype, Integer limit, Integer offset);
}