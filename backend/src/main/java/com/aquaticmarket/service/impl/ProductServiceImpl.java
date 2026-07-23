package com.aquaticmarket.service.impl;

import com.aquaticmarket.dto.ProductDetailDTO;
import com.aquaticmarket.dto.ProductSimpleDTO;
import com.aquaticmarket.dto.SearchProductDTO;
import com.aquaticmarket.entity.Product;
import com.aquaticmarket.entity.MiddleLab;
import com.aquaticmarket.entity.Specification;
import com.aquaticmarket.entity.ProductDetailImage;
import com.aquaticmarket.util.AESUtil;
import com.aquaticmarket.repository.MiddleLabRepository;
import com.aquaticmarket.repository.ProductDetailImageRepository;
import com.aquaticmarket.repository.ProductRepository;
import com.aquaticmarket.repository.SpecificationRepository;
import com.aquaticmarket.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestTemplate;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    @Value("${meilisearch.server.url}")
    private String searchServerUrl;

    private final ProductRepository productRepository;
    private final ProductDetailImageRepository productDetailImageRepository;
    private final MiddleLabRepository middleLabRepository;
    private final SpecificationRepository specificationRepository;
    private static final RestTemplate restTemplate = new RestTemplate();

    @Override
    public List<ProductSimpleDTO> findProductSimpleDTOsByRoleId(Long roleId, Pageable pageable) {
        // 根据roleId查询产品列表
        List<Product> products = productRepository.findByRoleIdAndMarkAsDeletedFalse(roleId, pageable);
        
        // 将Product转换为ProductSimpleDTO
        return products.stream()
                .map(product -> new ProductSimpleDTO(
                        AESUtil.encProductId(Long.toString(product.getId())),
                        product.getProductType(),
                        product.getProductStatus(),
                        product.getDetailType(),
                        product.getImageUrl(),
                        product.getProductName(),
                        product.getPrice(),
                        product.getSales(),
                        product.getRoleType()
                ))
                .collect(Collectors.toList());
    }

    @Override
    public Page<ProductSimpleDTO> findProductSimpleDTOsByProductStatus(String productStatus, Pageable pageable) {
        // 根据productStatus分页查询产品
        Page<Product> productPage = productRepository.findByProductStatusAndMarkAsDeletedFalse(productStatus, pageable);
        
        // 将Product分页数据转换为ProductSimpleDTO分页数据
        return productPage.map(product -> new ProductSimpleDTO(
                AESUtil.encProductId(Long.toString(product.getId())),
                product.getProductType(),
                product.getProductStatus(),
                product.getDetailType(),
                product.getImageUrl(),
                product.getProductName(),
                product.getPrice(),
                product.getSales(),
                product.getRoleType()
        ));
    }
    
    @Override
    public ProductDetailDTO getProductDetailDTOById(Long productId) {
        // 根据productId查询Product实体
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        
        if (product == null) {
            throw new IllegalArgumentException("Product not found with id: " + productId);
        }
        // 创建ProductDetailDTO对象
        ProductDetailDTO productDetailDTO = new ProductDetailDTO(
                AESUtil.encProductId(Long.toString(product.getId())),
                null, // roleId将通过setRoleId方法设置
                product.getProductName(),
                product.getProductType(),
                product.getProductStatus(),
                product.getDetailType(),
                product.getImageUrl(),
                product.getVideoUrl(),
                product.getPrice(),
                product.getAfterSalesDays(),
                product.getSales(),
                product.getDescription(),
                product.getUpdateTime(),
                null,
                null,
                null,
                product.getRoleType()
        );
        
        // 设置加密的roleId
        String encryptedRoleId = AESUtil.encRoleId(Long.toString(product.getRoleId()));
        productDetailDTO.setRoleId(encryptedRoleId);
        
        // 设置middle_lab
        Map<String, List<String>> middleLabMap = new HashMap<>();
        MiddleLab middleLab = middleLabRepository.findByProductId(productId);
        
        // 处理spePar1Name（非null才添加）
        String spePar1Name = middleLab.getSpePar1Name();
        if (spePar1Name != null && !spePar1Name.isEmpty()) {
            List<Object[]> value11 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_1");
            List<String> value1 = new ArrayList<>();
            value11.forEach(element -> {
                if (element != null && element.length > 0) {
                    value1.add(String.valueOf(element[0]));
                }
            });
            middleLabMap.put(spePar1Name, value1);
        }
        
        // 处理spePar2Name（非null才添加）
        String spePar2Name = middleLab.getSpePar2Name();
        if (spePar2Name != null && !spePar2Name.isEmpty()) {
            List<Object[]> value21 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_2");
            List<String> value2 = new ArrayList<>();
            value21.forEach(element -> {
                if (element != null && element.length > 0) {
                    value2.add(String.valueOf(element[0]));
                }
            });
            middleLabMap.put(spePar2Name, value2);
        }
        
        // 处理spePar3Name（非null才添加）
        String spePar3Name = middleLab.getSpePar3Name();
        if (spePar3Name != null && !spePar3Name.isEmpty()) {
            List<Object[]> value31 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_3");
            List<String> value3 = new ArrayList<>();
            value31.forEach(element -> {
                if (element != null && element.length > 0) {
                    value3.add(String.valueOf(element[0]));
                }
            });
            middleLabMap.put(spePar3Name, value3);
        }
        
        // 处理spePar4Name（非null才添加）
        String spePar4Name = middleLab.getSpePar4Name();
        if (spePar4Name != null && !spePar4Name.isEmpty()) {
            List<Object[]> value41 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_4");
            List<String> value4 = new ArrayList<>();
            value41.forEach(element -> {
                if (element != null && element.length > 0) {
                    value4.add(String.valueOf(element[0]));
                }
            });
            middleLabMap.put(spePar4Name, value4);
        }
        
        // 处理spePar5Name（非null才添加）
        String spePar5Name = middleLab.getSpePar5Name();
        if (spePar5Name != null && !spePar5Name.isEmpty()) {
            List<Object[]> value51 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_5");
            List<String> value5 = new ArrayList<>();
            value51.forEach(element -> {
                if (element != null && element.length > 0) {
                    value5.add(String.valueOf(element[0]));
                }
            });
            middleLabMap.put(spePar5Name, value5);
        }
        productDetailDTO.setMiddle_lab(middleLabMap);
        
        // 设置specifications
        List<Specification> specificationsResult = specificationRepository.findByProductId(productId);
        List<Map<String, Object>> specifications = new ArrayList<>();
        specificationsResult.forEach(ele ->{
            Map<String, Object>specificationDto = new HashMap<>();
            specificationDto.put("id", ele.getId());
            specificationDto.put("default", ele.getDefaultSpec());
            specificationDto.put("inventory", ele.getInventory());
            specificationDto.put("price",ele.getPrice());
            specificationDto.put("price1",ele.getPrice1());
            specificationDto.put("imageUrl",ele.getImageUrl());
            specificationDto.put(spePar1Name, ele.getSpePar1());
            if (spePar2Name != null && !spePar2Name.isEmpty()) {
                specificationDto.put(spePar2Name, ele.getSpePar2());
            }
            if (spePar3Name != null && !spePar3Name.isEmpty()) {
                specificationDto.put(spePar3Name, ele.getSpePar3());
            }
            if (spePar4Name != null && !spePar4Name.isEmpty()) {
                specificationDto.put(spePar4Name, ele.getSpePar4());
            }
            if (spePar5Name != null && !spePar5Name.isEmpty()) {
                specificationDto.put(spePar5Name, ele.getSpePar5());
            }
            specifications.add(specificationDto);
        });
        productDetailDTO.setSpecifications(specifications);
        // 设置detailImages
        List<ProductDetailImage> result = productDetailImageRepository.findByProductIdOrderBySortIndexAsc(productId);
      
        Map<Object, Object> detailImages = new HashMap<>();
        result.forEach(ele->{
            Map<Object, Object> vMap = new HashMap<>();
            vMap.put("url", ele.getImageUrl());
            vMap.put("mediaId", ele.getMediaId());
            detailImages.put(ele.getSortIndex(), vMap);
        });
        productDetailDTO.setDetailImages(detailImages);
        
        return productDetailDTO;
    }

    public SearchProductDTO getSearchProductDTOById(Long productId) {
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        
        if (product == null) {
            throw new IllegalArgumentException("Product not found with id: " + productId);
        }
        SearchProductDTO searchProductDTO = new SearchProductDTO(
            AESUtil.encProductId(Long.toString(product.getId())),
            product.getProductType(),
            product.getProductStatus(),
            product.getDetailType(),
            product.getImageUrl(),
            product.getProductName(),
            product.getPrice(),
            product.getSales(),
            product.getRoleType(),
            null,
            null,
            null
        );
        List<String> lab_keys = new ArrayList<>();
        List<String> lab_values = new ArrayList<>();
        List<String> lab_pairs = new ArrayList<>();
        MiddleLab middleLab = middleLabRepository.findByProductId(productId);

        String spePar1Name = middleLab.getSpePar1Name();
        if (spePar1Name != null && !spePar1Name.isEmpty()) {
            lab_keys.add(spePar1Name);
            List<Object[]> value11 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_1");
            value11.forEach(element -> {
                if (element != null && element.length > 0) {
                    lab_values.add(String.valueOf(element[0]));
                    lab_pairs.add(spePar1Name+"="+String.valueOf(element[0]));
                }
            });
        }

        String spePar2Name = middleLab.getSpePar2Name();
        if (spePar2Name != null && !spePar2Name.isEmpty()) {
            lab_keys.add(spePar2Name);
            List<Object[]> value21 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_2");
            value21.forEach(element -> {
                if (element != null && element.length > 0) {
                    lab_values.add(String.valueOf(element[0]));
                    lab_pairs.add(spePar2Name+"="+String.valueOf(element[0]));
                }
            });
        }

        String spePar3Name = middleLab.getSpePar3Name();
        if (spePar3Name != null && !spePar3Name.isEmpty()) {
            lab_keys.add(spePar3Name);
            List<Object[]> value31 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_3");
            value31.forEach(element -> {
                if (element != null && element.length > 0) {
                    lab_values.add(String.valueOf(element[0]));
                    lab_pairs.add(spePar3Name+"="+String.valueOf(element[0]));
                }
            });
        }

        String spePar4Name = middleLab.getSpePar4Name();
        if (spePar4Name != null && !spePar4Name.isEmpty()) {
            lab_keys.add(spePar4Name);
            List<Object[]> value41 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_4");
            value41.forEach(element -> {
                if (element != null && element.length > 0) {
                    lab_values.add(String.valueOf(element[0]));
                    lab_pairs.add(spePar4Name+"="+String.valueOf(element[0]));
                }
            });
        }

        String spePar5Name = middleLab.getSpePar5Name();
        if (spePar5Name != null && !spePar5Name.isEmpty()) {
            lab_keys.add(spePar5Name);
            List<Object[]> value51 = specificationRepository.findDistinctValuesByProductIdAndFieldName(productId, "spe_par_5");
            value51.forEach(element -> {
                if (element != null && element.length > 0) {
                    lab_values.add(String.valueOf(element[0]));
                    lab_pairs.add(spePar5Name+"="+String.valueOf(element[0]));
                }
            });
        }
        searchProductDTO.setLab_keys(lab_keys);
        searchProductDTO.setLab_values(lab_values);
        searchProductDTO.setLab_pairs(lab_pairs);

        return searchProductDTO;

    }

    public Map<String, Object> createSearchData (Long productId) {
        SearchProductDTO DTO = this.getSearchProductDTOById(productId);
        if(!DTO.getProductStatus().equals("热售中")) {
            throw new RuntimeException("product status invalid");
        }
        try{
            String url = String.format("http://%s/data/product/create", searchServerUrl);
            // 创建HTTP请求头，设置内容类型为JSON
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("DTO", DTO);
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            // 发送POST请求，并将images作为请求体
            log.debug("向搜索服务器发送请求: {}", url);
            ResponseEntity<Map> response = restTemplate.exchange(
                url, 
                HttpMethod.POST, 
                requestEntity, 
                Map.class
            );
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.debug("response："+response);
                return response.getBody();
            } else {
                log.error("新建搜索数据失败: {}", response.getStatusCodeValue());
                throw new RuntimeException("新建搜索数据失败");
            }
        } catch (Exception e) {
            log.error("新建搜索数据失败:"+e);
           throw new RuntimeException("新建搜索数据失败");
        }
    }

    public Map<String, Object> updateSearchData (Long productId) {
        SearchProductDTO DTO = this.getSearchProductDTOById(productId);
        if(!DTO.getProductStatus().equals("热售中")) {
            throw new RuntimeException("product status invalid");
        }
        try{
            String url = String.format("http://%s/data/product/update", searchServerUrl);
            // 创建HTTP请求头，设置内容类型为JSON
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("DTO", DTO);
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            // 发送POST请求，并将images作为请求体
            log.debug("向搜索服务器发送请求: {}", url);
            ResponseEntity<Map> response = restTemplate.exchange(
                url, 
                HttpMethod.POST, 
                requestEntity, 
                Map.class
            );
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.debug("response："+response);
                return response.getBody();
            } else {
                log.error("更新搜索数据失败: {}", response.getStatusCodeValue());
                throw new RuntimeException("更新搜索数据失败");
            }
        } catch (Exception e) {
            log.error("更新搜索数据失败:"+e);
            throw new RuntimeException("更新搜索数据失败");
        }
    }
    
    public Map<String, Object> deleteSearchData(Long productId) {
        Product p = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        if(p.getProductStatus().equals("热售中")) {
            throw new RuntimeException("product status invalid");
        }
        try{
            String indexName = AESUtil.encProductId(Long.toString(productId));
            String url = String.format("http://%s/data/product/delete", searchServerUrl);
            // 创建HTTP请求头，设置内容类型为JSON
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("documentId", indexName);
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            // 发送POST请求，并将images作为请求体
            log.debug("向搜索服务器发送请求: {}", url);
            ResponseEntity<Map> response = restTemplate.exchange(
                url, 
                HttpMethod.POST, 
                requestEntity, 
                Map.class
            );
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.debug("response："+response);
                return response.getBody();
            } else {
                log.error("删除搜索数据失败: {}", response.getStatusCodeValue());
                throw new RuntimeException("删除搜索数据失败");
            }
         } catch(Exception e) {
            log.error("删除搜索数据失败:"+e);
            throw new RuntimeException("删除搜索数据失败");
         }

    }

    public Map<String, Object> searchProductData(String keyWords, String detailType, String productType, String sortType, String roleId, String roletype, Integer limit, Integer offset) {
        try{
            String url = String.format("http://%s/data/product/search", searchServerUrl);
            // 创建HTTP请求头，设置内容类型为JSON
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("keyWords", keyWords);
            requestBody.put("roletype", roletype); 
            requestBody.put("limit", limit);
            requestBody.put("offset", offset);
            requestBody.put("sortType", sortType);
            requestBody.put("detailType", detailType);
            requestBody.put("productType", productType);
            requestBody.put("roleId", roleId); // 为搜索引擎日志准备的
            log.debug("向搜索服务器发送请求: {}", url);
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.exchange(
                url, 
                HttpMethod.POST, 
                requestEntity, 
                Map.class
            );
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.debug("response："+response);
                return response.getBody();
            } else {
                log.error("搜索数据失败: {}", response.getStatusCodeValue());
                throw new RuntimeException("搜索数据失败");
            }
        } catch (Exception e) {
            log.error("搜索数据失败:"+e);
            throw new RuntimeException("搜索数据失败");
        }
        
    }
}