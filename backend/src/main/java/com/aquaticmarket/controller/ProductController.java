package com.aquaticmarket.controller;

import com.aquaticmarket.dto.ProductSimpleDTO;
import com.aquaticmarket.dto.ProductDetailDTO;
import com.aquaticmarket.entity.Product;
import com.aquaticmarket.entity.Role;
import com.aquaticmarket.entity.MiddleLab;
import com.aquaticmarket.entity.MediaFile;
import com.aquaticmarket.entity.Specification;
import com.aquaticmarket.entity.ProductDetailSnapshot;
import com.aquaticmarket.entity.ProductDetailImage;

import com.aquaticmarket.service.MediaService;
import com.aquaticmarket.service.RoleService;
import com.aquaticmarket.service.ProductDetailSnapshotService;
import com.aquaticmarket.util.AESUtil;
import com.aquaticmarket.service.ProductService;
import com.aquaticmarket.repository.ProductRepository;
import com.aquaticmarket.repository.SpecificationRepository;
import com.aquaticmarket.repository.RUCorrelationRepository;
import com.aquaticmarket.repository.MiddleLabRepository;
import com.aquaticmarket.repository.MediaFileRepository;
import com.aquaticmarket.repository.ProductDetailImageRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Iterator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/product")
public class ProductController {
    private final ProductRepository productRepository;
    private final MiddleLabRepository middleLabRepository;
    private final RUCorrelationRepository rUCorrelationRepository;
    private final MediaFileRepository mediaFileRepository;
    private final SpecificationRepository specificationRepository;
    private final MediaService mediaService;
    private final ProductService productService;
    private final RoleService roleService;
    private final ProductDetailSnapshotService productDetailSnapshotService;
    private final ProductDetailImageRepository productDetailImageRepository;
    

    /**
     * 根据产品状态分页查询商品简要信息列表
     * @param productStatus 产品状态
     * @param page 页码（从0开始）
     * @param size 每页记录数，默认18
     * @return 分页查询结果
     */
    @Transactional(rollbackFor = Exception.class)
    @GetMapping("/listByStatus")
    public ResponseEntity<Map<String, Object>> getProductsByStatus(HttpServletRequest request,
            @RequestParam String productStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use listByStatus roleId:"+roleId);
        if (!verifyOprater(roleId)){
            return badRequest("no permission");
        }
        // 创建分页请求对象
        Pageable pageable = PageRequest.of(page, size);
        
        // 调用service层方法进行查询
        Page<ProductSimpleDTO> productPage = productService.findProductSimpleDTOsByProductStatus(productStatus, pageable);
        // 构建响应对象
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", productPage);
        
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 新建商品接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createProduct(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        long userId = rUCorrelationRepository.findByRoleId(roleId).getUserId();
        log.debug("use createProduct interFace roleId:"+roleId);
        List<Map<String, Object>> specifications = (List<Map<String, Object>>)requestBody.get("specifications");
        String productName = (String)requestBody.get("productName");
        String productType = (String)requestBody.get("productType");
        String detailType = (String)requestBody.get("detailType");
        Map<String, List<String>> middle_lab = (Map<String, List<String>>)requestBody.get("middle_lab");
        int afterSalesDays = (int)requestBody.get("afterSalesDays");
        String description = (String)requestBody.get("description");
        Map<String, Object> imagesMap = (Map<String, Object>)requestBody.get("meidas");
        log.debug("imagesMap.size():"+imagesMap.size());
        log.debug("specifications:"+specifications);
        log.debug("specifications.size():"+specifications.size());
        log.debug("middle_lab:"+middle_lab);
        int specificationFirstKey = imagesMap.size() - specifications.size() +1;
        Map<String, Object> mediares = new HashMap<>();
        // 验证商品参数
        ResponseEntity<Map<String, Object>> validationResult = validateProductParams(specifications, productName, productType, detailType, afterSalesDays, imagesMap);
        if (validationResult != null) {
            return validationResult;
        }
        // 防止重复提交
        Product oldProduct = productRepository.findByProductName(productName);
        if (oldProduct != null) {
            return badRequest("此商品已存在");
        }
        // 验证specifications长度
        if(specifications.size() > 32768) {
            return badRequest("specifications Exceed the limit");
        }
        // 只有营业中角色可发布商品
        if (!(roleService.findById(roleId).getRoleStatus() == 0)){
            return badRequest("角色状态不正确");
        }
        // 先创建product
        Product product = new Product();
        specifications.forEach(item ->{
            Object defaultObj = item.get("default");
            boolean isDefault = false;
            if (defaultObj instanceof Boolean) {
                isDefault = (Boolean) defaultObj;
            } else if (defaultObj instanceof String) {
                isDefault = "true".equalsIgnoreCase(((String) defaultObj).trim());
            }
            if (isDefault){
                Object pObj = item.get("price");
                BigDecimal p = BigDecimal.ZERO;
                if (pObj instanceof Number) {
                    p = BigDecimal.valueOf(((Number) pObj).doubleValue());
                } else if (pObj instanceof String) {
                    String ps = ((String) pObj).trim();
                    p = new BigDecimal(ps);
                }
                product.setPrice(p);
                log.debug("product.getprice:"+product.getPrice());
                return;
            }
        });
        product.setAfterSalesDays(afterSalesDays);
        product.setRoleId(roleId);
        product.setRoleType(roleService.findById(roleId).getRoleType());
        product.setProductName(productName);
        product.setProductType(productType);
        product.setDetailType(detailType);
        product.setProductStatus("审核中");
        product.setDescription(description);
        product.setSales(0);
        Product savedProduct = productRepository.save(product);
        log.debug("savedProduct.getid:"+savedProduct.getId());
        // 处理middle_lab
        MiddleLab middleLab = new MiddleLab();
        middleLab.setProductId(savedProduct.getId());
        // 遍历middle_lab
        for (String key : middle_lab.keySet()){
            if(middleLab.getSpePar1Name() == null){
                middleLab.setSpePar1Name(key);
                continue;
            }
            if(middleLab.getSpePar2Name() == null){
                middleLab.setSpePar2Name(key);
                continue;
            }
            if(middleLab.getSpePar3Name() == null){
                middleLab.setSpePar3Name(key);
                continue;
            }
            if(middleLab.getSpePar4Name() == null){
                middleLab.setSpePar4Name(key);
                continue;
            }
            if(middleLab.getSpePar5Name() == null){
                middleLab.setSpePar5Name(key);
                continue;
            }
        }
        MiddleLab savedmiddleLab = middleLabRepository.save(middleLab);
        log.debug("savedmiddleLab.getid:"+savedmiddleLab.getId());
        // 上传到媒体服务器
        mediares = mediaService.uploadImages(userId, imagesMap);
        Map <String, Object>resImages =(Map <String, Object>) mediares.get("data");
        log.debug("resImages:"+resImages);
        // 为详情图定义自增容器
        AtomicInteger sortIndex = new AtomicInteger(0);
        // 遍历imagesMap
        for (Map.Entry<String, Object> entry : imagesMap.entrySet()) {
            String key = entry.getKey();
            Map <String, String>image =(Map <String, String>)entry.getValue();
            Map <String, Object>resimage =(Map <String, Object>)resImages.get(key);
            MediaFile mediaFile = new MediaFile();
            mediaFile.setFileSize(((Integer)resimage.get("fileSize")).longValue());
            mediaFile.setFileType(resimage.get("fileType").toString());
            mediaFile.setFullUrl(resimage.get("fileUrl").toString());
            // mediaFile.setThumbnailUrl(resimage.get("thumbnailUrl").toString());  //由于时间紧迫暂不开发视频缩略图
            mediaFile.setPurpose(image.get("purpose"));
            mediaFile.setIsPublic(Boolean.parseBoolean(image.get("isPublic")));
            mediaFile.setRoleId(roleId);
            mediaFile.setProductId(savedProduct.getId());
            MediaFile savedMediaFile = mediaFileRepository.save(mediaFile);
            if (savedMediaFile.getPurpose().equals("PRODUCTVIDEO")){
                savedProduct.setVideoUrl(savedMediaFile.getFullUrl());
            }
            else if (savedMediaFile.getPurpose().equals("SPECIFICATIONS")){
                Specification specification = new Specification();
                Map<String, Object> specMap = specifications.get(Integer.valueOf(key)-specificationFirstKey);
                // 安全处理defaultSpec
                Object defaultObj = specMap.get("default");
                boolean isDefault = false;
                if (defaultObj instanceof Boolean) {
                    isDefault = (Boolean) defaultObj;
                } else if (defaultObj instanceof String) {
                    isDefault = "true".equalsIgnoreCase(((String) defaultObj).trim());
                }
                specification.setDefaultSpec(isDefault);
                // 安全处理price
                Object priceObj = specMap.get("price");
                BigDecimal price = BigDecimal.ZERO;
                if (priceObj instanceof String) {
                    price = new BigDecimal((String) priceObj);
                } else if (priceObj instanceof Number) {
                    price = BigDecimal.valueOf(((Number) priceObj).doubleValue());
                }
                specification.setPrice(price);
                // 安全处理price1
                Object price1Obj = specMap.get("price1");
                BigDecimal price1 = BigDecimal.ZERO;
                if (price1Obj instanceof String) {
                    price1 = new BigDecimal((String) price1Obj);
                } else if (price1Obj instanceof Number) {
                    price1 = BigDecimal.valueOf(((Number) price1Obj).doubleValue());
                }
                specification.setPrice1(price1);
                specification.setProductId(savedProduct.getId());
                specification.setImageUrl(savedMediaFile.getFullUrl());
                // 安全处理spePar1
                Object spePar1Obj = specMap.get(middleLab.getSpePar1Name());
                String spePar1 = spePar1Obj != null ? spePar1Obj.toString() : null;
                specification.setSpePar1(spePar1);
                
                // 安全处理spePar2
                Object spePar2Obj = specMap.get(middleLab.getSpePar2Name());
                String spePar2 = spePar2Obj != null ? spePar2Obj.toString() : null;
                specification.setSpePar2(spePar2);
                
                // 安全处理spePar3
                Object spePar3Obj = specMap.get(middleLab.getSpePar3Name());
                String spePar3 = spePar3Obj != null ? spePar3Obj.toString() : null;
                specification.setSpePar3(spePar3);
                
                // 安全处理spePar4
                Object spePar4Obj = specMap.get(middleLab.getSpePar4Name());
                String spePar4 = spePar4Obj != null ? spePar4Obj.toString() : null;
                specification.setSpePar4(spePar4);
                
                // 安全处理spePar5
                Object spePar5Obj = specMap.get(middleLab.getSpePar5Name());
                String spePar5 = spePar5Obj != null ? spePar5Obj.toString() : null;
                specification.setSpePar5(spePar5);
                
                // 安全处理库存
                Object inventoryObj = specMap.get("inventory");
                Integer inventory = 0;
                if (inventoryObj instanceof String) {
                    inventory = Integer.parseInt((String) inventoryObj);
                } else if (inventoryObj instanceof Number) {
                    inventory = ((Number) inventoryObj).intValue();
                }
                // 确保库存不为负数
                inventory = Math.max(0, inventory);
                specification.setInventory(inventory);
                
                specificationRepository.save(specification);
            }
            else if(savedMediaFile.getPurpose().equals("PRODUCTDETAIL")){
                ProductDetailImage newDetailImage = new ProductDetailImage();
                newDetailImage.setImageUrl(savedMediaFile.getFullUrl());
                newDetailImage.setProductId(savedProduct.getId());
                newDetailImage.setMediaId(savedMediaFile.getId());
                // 排序自增
                newDetailImage.setSortIndex(sortIndex.getAndIncrement());
                productDetailImageRepository.save(newDetailImage);
            }
            else{log.debug("purpose:"+savedMediaFile.getPurpose());
                throw new RuntimeException("purpose invalid");
            }
            
        }
        // 更新主图url并保存
        Specification mainSpec = specificationRepository.findByProductIdAndDefaultSpecIsTrue(savedProduct.getId());
        savedProduct.setImageUrl(mainSpec.getImageUrl());
        productRepository.save(savedProduct);
        // 创建快照
        ProductDetailDTO DTO = productService.getProductDetailDTOById(savedProduct.getId());
        ProductDetailSnapshot snapshot = productDetailSnapshotService.createSnapshot(DTO, "create", roleService.findById(roleId).getNickName());
        // 应答
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("ProductDetailSnapshot:", snapshot.getSnapshotJson());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }
    
    // 更新商品详情接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateProduct(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        long userId = rUCorrelationRepository.findByRoleId(roleId).getUserId();
        log.debug("use updateProduct interFace roleId:"+roleId);
        List<Map<String, Object>> specifications = (List<Map<String, Object>>)requestBody.get("specifications");
        Map<String, Map<String, Object>> detailImages = (Map<String,Map<String, Object>>)requestBody.get("detailImages");
        Boolean videoChanged = (Boolean)requestBody.get("videoChanged");
        String productName = (String)requestBody.get("productName");
        String productType = (String)requestBody.get("productType");
        String detailType = (String)requestBody.get("detailType");
        Map<String, List<String>> middle_lab = (Map<String, List<String>>)requestBody.get("middle_lab");
        int afterSalesDays = (int)requestBody.get("afterSalesDays");
        String description = (String)requestBody.get("description");
        log.debug("productDetailSnapshotId:"+(String)requestBody.get("productDetailSnapshotId"));
        long productDetailSnapshotId = AESUtil.decSnapshotId((String)requestBody.get("productDetailSnapshotId"));
        Map<String, Object> imagesMap = (Map<String, Object>)requestBody.get("meidas");
        log.debug("imagesMap.size():"+imagesMap.size());
        log.debug("specifications:"+specifications);
        log.debug("specifications.size():"+specifications.size());
        log.debug("middle_lab:"+middle_lab);
        // int specificationFirstKey = imagesMap.size() - specifications.size() +1;
        Map<String, Object> mediares = new HashMap<>();
        // 验证商品参数
        ResponseEntity<Map<String, Object>> validationResult = validateProductParams(specifications, productName, productType, detailType, afterSalesDays, imagesMap);
        if (validationResult != null) {
            return validationResult;
        }
        long productId = productDetailSnapshotService.findById(productDetailSnapshotId)
                            .map(snapshot -> (long)snapshot.getProductId())
                            .orElse(null);
        Product oldProduct = productRepository.findById(productId).orElse(null);
        if(oldProduct == null) {
            return badRequest("target product is null");
        }

        // 验证操作人是商品owner
        if(roleId != oldProduct.getRoleId()) {
            return badRequest("no permission");
        }
        // 防止重复提交
        if (!oldProduct.getProductStatus().equals("修改中")) {
            return badRequest("商品不在修改中");
        }
        // 验证specifications长度
        if(specifications.size() > 32768) {
            return badRequest("specifications Exceed the limit");
        }
        // 处理middle_lab
        MiddleLab middleLab = new MiddleLab();
        // 删除旧middleLab
        MiddleLab oldMiddleLab = middleLabRepository.findByProductId(oldProduct.getId());
        middleLabRepository.delete(oldMiddleLab);
        // 设置新middleLab
        middleLab.setProductId(oldProduct.getId());
        // 遍历middle_lab
        for (String key : middle_lab.keySet()){
            if(middleLab.getSpePar1Name() == null){
                middleLab.setSpePar1Name(key);
                continue;
            }
            if(middleLab.getSpePar2Name() == null){
                middleLab.setSpePar2Name(key);
                continue;
            }
            if(middleLab.getSpePar3Name() == null){
                middleLab.setSpePar3Name(key);
                continue;
            }
            if(middleLab.getSpePar4Name() == null){
                middleLab.setSpePar4Name(key);
                continue;
            }
            if(middleLab.getSpePar5Name() == null){
                middleLab.setSpePar5Name(key);
                continue;
            }
        }
        MiddleLab savedmiddleLab = middleLabRepository.save(middleLab);
        log.debug("savedmiddleLab.getid:"+savedmiddleLab.getId());
        // 处理删除旧视频且没有新视频的情况
        if(imagesMap.size() > 0) {
            Map<String, String> firstElement = (Map<String, String>)imagesMap.entrySet().iterator().next().getValue();
            log.debug("firstElement.get（purpose）:"+firstElement.get("purpose"));
            if(!firstElement.get("purpose").equals("PRODUCTVIDEO") && videoChanged) {
                if(oldProduct.getVideoUrl() == null) {
                    return badRequest("video invalid");
                }
                // 软删除旧视频
                MediaFile oldFile =  mediaFileRepository.findByfullUrl(oldProduct.getVideoUrl()).orElse(null);
                oldFile.setMarkAsDeleted(true);
                mediaFileRepository.save(oldFile);
                // 移除商品信息中的视频url
                oldProduct.setVideoUrl(null);
            }
        }
        // 处理未修改图片的规格明细
        List<Long> survivingSpecId = new ArrayList<>();
        List<Integer> changedSpecKey = new ArrayList<>();
        AtomicInteger SpecIndex = new AtomicInteger(0);
        specifications.forEach(ele ->{
            int index = SpecIndex.getAndIncrement();
            Map<String, Object> specification = ele;
            if(specification.get("imageUrl") != null && specification.get("imageUrl").equals("changed") ){
                changedSpecKey.add(index);
            }else {
                Specification oldSpecification = specificationRepository.findById(((Number)specification.get("id")).longValue()).orElse(null);
                survivingSpecId.add(((Number)specification.get("id")).longValue());
                // 安全处理defaultSpec，兼容Boolean和String
                Object defaultObj = specification.get("default");
                boolean isDefault = false;
                if (defaultObj instanceof Boolean) {
                    isDefault = (Boolean) defaultObj;
                } else if (defaultObj instanceof String) {
                    isDefault = "true".equalsIgnoreCase(((String) defaultObj).trim());
                }
                oldSpecification.setDefaultSpec(isDefault);
                oldSpecification.setInventory((Integer)specification.get("inventory"));
                oldSpecification.setPrice(BigDecimal.valueOf(((Number) specification.get("price")).doubleValue()));
                oldSpecification.setPrice1(BigDecimal.valueOf(((Number) specification.get("price1")).doubleValue()));
                oldSpecification.setSpePar1((String)specification.get(savedmiddleLab.getSpePar1Name()));
                oldSpecification.setSpePar2((String)specification.get(savedmiddleLab.getSpePar2Name()));
                oldSpecification.setSpePar3((String)specification.get(savedmiddleLab.getSpePar3Name()));
                oldSpecification.setSpePar4((String)specification.get(savedmiddleLab.getSpePar4Name()));
                oldSpecification.setSpePar5((String)specification.get(savedmiddleLab.getSpePar5Name()));
                Specification savedSpec = specificationRepository.save(oldSpecification);
                log.debug("savedSpec.getDefaultSpec():"+savedSpec.getDefaultSpec());
            }
        });
        // 删除已更改图片的规格明细
        List<Long> oldIdList = specificationRepository.findIdListByProductId(oldProduct.getId());
        List<Long> toDList = new ArrayList<>();
        oldIdList.forEach(ele -> {
            if(!survivingSpecId.contains(ele)) {
                toDList.add(ele);
                // 软删除mediafile
                String url = specificationRepository.findById(ele).orElse(null).getImageUrl();
                MediaFile oldFile = mediaFileRepository.findByfullUrl(url).orElse(null);
                oldFile.setMarkAsDeleted(true);
                mediaFileRepository.save(oldFile);
            }
        });
        specificationRepository.deleteByProductIdAndIdIn(oldProduct.getId(), toDList);

        // 处理未更换的详情图
        List<Integer> changedDetaiImages =  new ArrayList<>();
        List<Long> survivingDetailIds =  new ArrayList<>();
        List<Long> oldDetailIdList =  productDetailImageRepository.findMediaIdListByProductId(oldProduct.getId());
        // 先修改未换图片的sortIndex
        for(Map.Entry<String,Map<String, Object>> entry : detailImages.entrySet()) {
            int key = Integer.valueOf(entry.getKey());
            Map<String, Object> valueMap = entry.getValue();
            Object midObj = valueMap.get("mediaId");
            long mediaId = (midObj == null) ? -1L : ((Number) midObj).longValue();
            if(mediaId != -1) {
                log.debug("mediaId:"+mediaId);
                survivingDetailIds.add(mediaId);
                ProductDetailImage oldDetailImage = productDetailImageRepository.findByMediaId(mediaId).orElse(null);
                if(oldDetailImage == null){
                    return badRequest("detaileImages invalid");
                }
                oldDetailImage.setSortIndex(key);
                productDetailImageRepository.save(oldDetailImage);
            }else {
                changedDetaiImages.add(key);
            }
        }
        // 删除不在幸存列表中的详情图
        oldDetailIdList.forEach(ele->{
            if(!survivingDetailIds.contains(ele)) {
                ProductDetailImage toDImage = productDetailImageRepository.findByMediaId(ele).orElse(null);
                // 软删除medaiFile
                MediaFile mf = mediaFileRepository.findById(ele).orElse(null);
                mf.setMarkAsDeleted(true);
                // 删除详情图
                productDetailImageRepository.delete(toDImage);
                log.debug("删除详情图mediaId:"+ele);
            }
        });
        
        // 上传到媒体服务器
        if(imagesMap.size()>0){
            mediares = mediaService.uploadImages(userId, imagesMap);
            Map <String, Object>resImages =(Map <String, Object>) mediares.get("data");
            log.debug("resImages:"+resImages);
            // 为新规格明细定义迭代器
            Iterator<Integer> specKeyIter = changedSpecKey.iterator();
            // 为新详情图定义迭代器
            Iterator<Integer> detailKeyIter = changedDetaiImages.iterator();
            // 遍历imagesMap
            for (Map.Entry<String, Object> entry : imagesMap.entrySet()) {
                String key = entry.getKey();
                Map <String, String>image =(Map <String, String>)entry.getValue();
                Map <String, Object>resimage =(Map <String, Object>)resImages.get(key);
                MediaFile mediaFile = new MediaFile();
                mediaFile.setFileSize(((Integer)resimage.get("fileSize")).longValue());
                mediaFile.setFileType(resimage.get("fileType").toString());
                mediaFile.setFullUrl(resimage.get("fileUrl").toString());
                // mediaFile.setThumbnailUrl(resimage.get("thumbnailUrl").toString());  //由于时间紧迫暂不开发视频缩略图
                mediaFile.setPurpose(image.get("purpose"));
                mediaFile.setIsPublic(Boolean.parseBoolean(image.get("isPublic")));
                mediaFile.setRoleId(roleId);
                mediaFile.setProductId(oldProduct.getId());
                MediaFile savedMediaFile = mediaFileRepository.save(mediaFile);
                if (savedMediaFile.getPurpose().equals("PRODUCTVIDEO")){
                    // 处理替换视频的情况
                    if (oldProduct.getVideoUrl() != null) {
                        // 软删除原视频
                        mediaFileRepository.findByfullUrl(oldProduct.getVideoUrl()).orElse(null).setMarkAsDeleted(true);
                    }
                    oldProduct.setVideoUrl(savedMediaFile.getFullUrl());
                }
                // 处理更换或增加规格图的情况
                else if (savedMediaFile.getPurpose().equals("SPECIFICATIONS")){
                    Specification specification = new Specification();
                    // 已更改图片规格明细总数检查
                    if (!specKeyIter.hasNext()){ throw new RuntimeException("spec images mismatch");}
                    Map<String, Object> specMap = specifications.get(specKeyIter.next());
                    // 安全处理defaultSpec
                    Object defaultObj = specMap.get("default");
                    boolean isDefault = false;
                    if (defaultObj instanceof Boolean) {
                        isDefault = (Boolean) defaultObj;
                    } else if (defaultObj instanceof String) {
                        isDefault = "true".equalsIgnoreCase(((String) defaultObj).trim());
                    }
                    specification.setDefaultSpec(isDefault);
                    // 安全处理price
                    Object priceObj = specMap.get("price");
                    BigDecimal price = BigDecimal.ZERO;
                    if (priceObj instanceof String) {
                        price = new BigDecimal((String) priceObj);
                    } else if (priceObj instanceof Number) {
                        price = BigDecimal.valueOf(((Number) priceObj).doubleValue());
                    }
                    specification.setPrice(price);
                    // 安全处理price1
                    Object price1Obj = specMap.get("price1");
                    BigDecimal price1 = BigDecimal.ZERO;
                    if (price1Obj instanceof String) {
                        price1 = new BigDecimal((String) price1Obj);
                    } else if (price1Obj instanceof Number) {
                        price1 = BigDecimal.valueOf(((Number) price1Obj).doubleValue());
                    }
                    specification.setPrice1(price1);
                    specification.setProductId(oldProduct.getId());
                    specification.setImageUrl(savedMediaFile.getFullUrl());
                    // 安全处理spePar1
                    Object spePar1Obj = specMap.get(middleLab.getSpePar1Name());
                    String spePar1 = spePar1Obj != null ? spePar1Obj.toString() : null;
                    specification.setSpePar1(spePar1);
                    
                    // 安全处理spePar2
                    Object spePar2Obj = specMap.get(middleLab.getSpePar2Name());
                    String spePar2 = spePar2Obj != null ? spePar2Obj.toString() : null;
                    specification.setSpePar2(spePar2);
                    
                    // 安全处理spePar3
                    Object spePar3Obj = specMap.get(middleLab.getSpePar3Name());
                    String spePar3 = spePar3Obj != null ? spePar3Obj.toString() : null;
                    specification.setSpePar3(spePar3);
                    
                    // 安全处理spePar4
                    Object spePar4Obj = specMap.get(middleLab.getSpePar4Name());
                    String spePar4 = spePar4Obj != null ? spePar4Obj.toString() : null;
                    specification.setSpePar4(spePar4);
                    
                    // 安全处理spePar5
                    Object spePar5Obj = specMap.get(middleLab.getSpePar5Name());
                    String spePar5 = spePar5Obj != null ? spePar5Obj.toString() : null;
                    specification.setSpePar5(spePar5);
                    
                    // 安全处理库存
                    Object inventoryObj = specMap.get("inventory");
                    Integer inventory = 0;
                    if (inventoryObj instanceof String) {
                        inventory = Integer.parseInt((String) inventoryObj);
                    } else if (inventoryObj instanceof Number) {
                        inventory = ((Number) inventoryObj).intValue();
                    }
                    // 确保库存不为负数
                    inventory = Math.max(0, inventory);
                    specification.setInventory(inventory);
                    
                    specificationRepository.save(specification);
                }
                // 处理更换或增加详情图的情况
                else if(savedMediaFile.getPurpose().equals("PRODUCTDETAIL")){
                    ProductDetailImage newDetailImage = new ProductDetailImage();
                    // 已更改详情图总数检查
                    if (!detailKeyIter.hasNext()){throw new RuntimeException("detail images mismatch");}
                    newDetailImage.setImageUrl(savedMediaFile.getFullUrl());
                    newDetailImage.setProductId(oldProduct.getId());
                    newDetailImage.setMediaId(savedMediaFile.getId());
                    // 按照changedDetaiImages的元素依次赋值
                    newDetailImage.setSortIndex(detailKeyIter.next());
                    productDetailImageRepository.save(newDetailImage);
                }
                else{log.debug("purpose:"+savedMediaFile.getPurpose());
                    throw new RuntimeException("purpose invalid");
                }
                
            }
            // 已更改图片规格明细总数检查
            if (specKeyIter.hasNext()) { throw new RuntimeException("spec images mismatch: remaining indices"); }
            // 已更改详情图总数检查
            if (detailKeyIter.hasNext()) { throw new RuntimeException("detail images mismatch: remaining indices"); }
        }
        // 更新主图url并保存
        // 校验默认规格计数，确保恰好一个默认项
        List<Specification> specsForCheck = specificationRepository.findByProductId(oldProduct.getId());
        long defaultCount = specsForCheck.stream().filter(Specification::getDefaultSpec).count();
        if (defaultCount != 1) {
            log.debug("defaultSpec count for product {}: {},specsForCheck.size():{}", oldProduct.getId(), defaultCount, specsForCheck.size());
            return badRequest("默认规格计数不为1: " + defaultCount);
        }
        // 强制刷新到数据库，确保后续查询可见最新defaultSpec状态
        specificationRepository.flush();
        log.debug("oldProduct.getId():"+oldProduct.getId());
        Specification mainSpec = specificationRepository.findByProductIdAndDefaultSpecIsTrue(oldProduct.getId());
        if (mainSpec == null) {
            return badRequest("默认规格不存在");
        }
        oldProduct.setImageUrl(mainSpec.getImageUrl());
        oldProduct.setPrice(mainSpec.getPrice());
        oldProduct.setProductName(productName);
        oldProduct.setProductType(productType);
        oldProduct.setDetailType(detailType);
        oldProduct.setDescription(description);
        oldProduct.setProductStatus("审核中");
        productRepository.save(oldProduct);
        // 创建快照
        ProductDetailDTO DTO = productService.getProductDetailDTOById(oldProduct.getId());
        productDetailSnapshotService.createSnapshot(DTO, "update", Long.toString(roleId));
        // 应答
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 检查商品重名接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/checkName")
    public ResponseEntity<Map<String, Object>> checkName(@RequestBody Map<String, Object> requestBody){
        Product founProduct = productRepository.findByProductName((String)requestBody.get("productName"));
        if (founProduct == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
        }else {
            Map<String, Object> response = new HashMap<>();
            response.put("code", 400);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
        }
    }
    
    // 根据角色ID查询商品简要信息列表
    @Transactional(rollbackFor = Exception.class)
    @GetMapping("/listByRoleId")
    public ResponseEntity<Map<String, Object>> listProductsByRoleId(HttpServletRequest request,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "6") int size)
        {long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("查询角色ID为{}的商品列表", roleId);
        Pageable pageable = PageRequest.of(page, size);
        List<ProductSimpleDTO> productList = productService.findProductSimpleDTOsByRoleId(roleId, pageable);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", productList);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 访问产品所有数据
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/detail")
    public ResponseEntity<Map<String, Object>> productDetail(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use productDetail interface roleId:"+roleId); // TODO 开发访问记录
        log.debug("prstr:"+(String)requestBody.get("productId"));
        long productId = AESUtil.decProductId((String)requestBody.get("productId"));
        ProductDetailSnapshot productDetailSnapshot = productDetailSnapshotService.getLatestSnapshotByProductId(productId).orElse(null);
        log.debug("是否非运维："+!verifyOprater(roleId));
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        if(product == null){
            return badRequest("product is null");
        }
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        // 加密snapshotId
        response.put("productDetailSnapshotId", AESUtil.encSnapshotId(Long.toString(productDetailSnapshot.getId())));
        // 返回快照内容对象而非哈希
        try {
            ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            JsonNode snapshotNode = mapper.readTree(productDetailSnapshot.getSnapshotJson());
            response.put("data", snapshotNode);
        } catch (Exception e) {
            // 兜底：若解析失败，返回原始字符串
            response.put("data", productDetailSnapshot.getSnapshotJson());
        }
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 商品审核
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/audit")
    public ResponseEntity<Map<String, Object>> productAudit(HttpServletRequest request, @RequestBody Map<String, Object> requestBody){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use productAudit interface roleId:"+roleId);
        boolean isOprater = verifyOprater(roleId);
        if (!isOprater) {
            return badRequest("no permission");
        }
        String auditStatus = (String)requestBody.get("auditStatus");
        String encProductId = (String)requestBody.get("productId"); 
        Long productId = AESUtil.decProductId(encProductId);
        log.debug("productId:"+productId);
        Product targeProduct = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        // 防恶意攻击
        if(targeProduct == null) {
            return badRequest("product not found");
        }
        // 防重复提交
        if(!targeProduct.getProductStatus().equals("审核中")){
            return badRequest("商品已审核");
        }
        if(auditStatus.equals("通过")){
            targeProduct.setProductStatus("热售中");
            productRepository.save(targeProduct);
            // 创建快照
            ProductDetailDTO DTO = productService.getProductDetailDTOById(productId);
            productDetailSnapshotService.createSnapshot(DTO, "publish", Long.toString(roleId));
            // 创建搜索数据
            productService.createSearchData(productId);
            // 应答
            Map<String, Object> respone = new HashMap<>();
            respone.put("code", 200);
            return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
        }else {
            targeProduct.setProductStatus("修改中");
            productRepository.save(targeProduct);
            // 创建快照
            ProductDetailDTO DTO = productService.getProductDetailDTOById(productId);
            productDetailSnapshotService.createSnapshot(DTO, "unpublish", Long.toString(roleId));
            // 删除搜索数据
            productService.deleteSearchData(productId);
            log.debug("下架成功");
             // 应答
            Map<String, Object> respone = new HashMap<>();
            respone.put("code", 400);
            return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
        }
    }
    
    // 访问规格信息
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/getSpecifications")
    public ResponseEntity<Map<String, Object>> getSpecifications(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use getSpecifications interface roleId:"+roleId);
        long productId = AESUtil.decProductId((String)requestBody.get("productId"));
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        // 验证product归属
        if(product == null || roleId !=product.getRoleId()) {
            return badRequest("no permission");
        }
        // 应答数据
        ProductDetailDTO DTO = productService.getProductDetailDTOById(productId);
        List<Map<String, Object>>specifications = DTO.getSpecifications();
        // 应答
        Map<String, Object>respone = new HashMap<>();
        respone.put("specifications", specifications);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
    }

    // 切换主营规格接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/submitDefaulSpecification")
    public ResponseEntity<Map<String, Object>> submitDefaulSpecification(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use submitDefaulSpecification interface roleId:"+roleId); 
        long specificationId = Long.valueOf((String)requestBody.get("specificationId"));
        Specification specification = specificationRepository.findById(specificationId).orElse(null);
        if(specification == null) {
            return badRequest("specification is null");
        }
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(specification.getProductId());
        if(product == null) {
             return badRequest("product is null");
        }
        if(product.getRoleId() != roleId) {
            return badRequest("not permission");
        }
        if(!product.getProductStatus().equals("热售中")) {
            return badRequest("product status invalid");
        }
        Specification old = specificationRepository.findByProductIdAndDefaultSpecIsTrue(specification.getProductId());
        if(specification.equals(old)){
            return badRequest("无需更改");
        }
        // 24小时内只能切换1次
        ProductDetailSnapshot productDetailSnapshot = productDetailSnapshotService.getLatestSnapshotByProductId(product.getId()).orElse(null);
        if(productDetailSnapshot.getCreatedAt().plusHours(24).isAfter(LocalDateTime.now())){
            return badRequest(String.valueOf(ChronoUnit.HOURS.between(LocalDateTime.now(),productDetailSnapshot.getCreatedAt().plusHours(24)))+"小时后可改");
        }
        old.setDefaultSpec(false);
        specificationRepository.save(old);
        specification.setDefaultSpec(true);
        specificationRepository.save(specification);
        product.setImageUrl(specification.getImageUrl());
        product.setPrice(specification.getPrice());
        productRepository.save(product);
        // 创建商品快照
        ProductDetailDTO DTO = productService.getProductDetailDTOById(product.getId());
        productDetailSnapshotService.createSnapshot(DTO, "set_default_spec", Long.toString(roleId));
        // 更新搜索数据
        productService.updateSearchData(product.getId());
        Map<String, Object>respone = new HashMap<>();
        respone.put("code", 200);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
    }

    // 下架接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/unpublish")
    public ResponseEntity<Map<String, Object>> unpublish(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use unpublish interface roleId:"+roleId); 
        long productId = AESUtil.decProductId((String)requestBody.get("productId"));
        Product product  = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        if(product == null) {
            return badRequest("product is null");
        }
        // 防重复提交
        if(product.getProductStatus().equals("修改中")){
            return badRequest("商品已下架");
        }
        // 校验权限
        if(!verifyOprater(roleId) && product.getRoleId() !=roleId) {
            return badRequest("no permission");
        }
        // 下架商品
        product.setProductStatus("修改中");
        // 新建快照
        ProductDetailDTO DTO = productService.getProductDetailDTOById(productId);
        productDetailSnapshotService.createSnapshot(DTO, "unpublish", Long.toString(roleId));
        // 删除搜索数据
        productService.deleteSearchData(productId);
        //应答
        Map<String, Object> respone = new HashMap<>();
        respone.put("code", 200);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
    }
    
    // 上架状态改库存接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/changeInventory")
    public ResponseEntity<Map<String, Object>> changeInventory(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use changeInventory interface roleId:"+roleId);
        Map<String, Integer> inventorys = (Map<String, Integer>)requestBody.get("inventorys");
        log.debug("inventorys:{}", inventorys);
        // 验证商品所有者
        long firstSpecificationId = Long.valueOf(inventorys.keySet().stream().findFirst().orElse("-1"));
        if(firstSpecificationId == -1l) {
            return badRequest("no data submited");
        }
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(specificationRepository.findById(firstSpecificationId).orElse(null).getProductId());
        if(product == null){
            return badRequest("invalid specification");
        }
        if(roleId != product.getRoleId()) {
            return badRequest("no permission");
        }
        for(Map.Entry<String, Integer> entry : inventorys.entrySet()) {
            long specificationId = Long.valueOf(entry.getKey());
            int inventory = entry.getValue();
            Specification s = specificationRepository.findById(specificationId).orElse(null);
            if(s == null) {
                return badRequest("invalid specificationId");
            }
            s.setInventory(inventory);
            specificationRepository.save(s);
        }
        // 新建快照
        ProductDetailDTO DTO = productService.getProductDetailDTOById(product.getId());
        productDetailSnapshotService.createSnapshot(DTO, "inventory_change", Long.toString(roleId));
        //应答
        Map<String, Object> respone = new HashMap<>();
        respone.put("code", 200);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
    }

    // 商家删除商品接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/delete")
    public ResponseEntity<Map<String, Object>> delete(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use delete interface roleId:"+roleId); 
        long productId = AESUtil.decProductId((String)requestBody.get("productId"));
        Product product = productRepository.findByIdAndMarkAsDeletedFalse(productId);
        if(product == null) {
            return badRequest("product not found");
        }
        else if(product.getRoleId() != roleId) {
            return badRequest("no permission");
        }
        else if(!product.getProductStatus().equals("修改中")) {
            return badRequest("请先下架");
        }
        else {
            // 先获取商品详情DTO（在标记为删除之前）
            ProductDetailDTO DTO = productService.getProductDetailDTOById(product.getId());
            
            // 标记为删除
            product.setMarkAsDeleted(true);
            Product saved = productRepository.save(product);
            if(!saved.getMarkAsDeleted()) {
                throw new RuntimeException("product set mark as deleted failed");
            }
            
            // 新建快照
            productDetailSnapshotService.createSnapshot(DTO, "delete", Long.toString(roleId));
            Map<String, Object> respone = new HashMap<>();
            respone.put("code", 200);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(respone);
        }
    }
    // 验证是否是运维人员
    private boolean verifyOprater (long roleId) {
        Role operater = roleService.findById(roleId);
        log.debug("operater.getRoleType:"+operater.getRoleType());
        return operater.getRoleType().equals("运维");
    }

    // 验证商品参数
    private ResponseEntity<Map<String, Object>> validateProductParams(
            List<Map<String, Object>> specifications, 
            String productName, 
            String productType, 
            String detailType,
            int afterSalesDays, 
            Map<String, Object> imagesMap) {
        
        // 1. 验证商品名称不能为空
        if (productName == null || productName.trim().isEmpty()) {
            return badRequest("商品名称不能为空");
        }
        
        // 2. 验证类型不能为空
        if (productType == null || productType.trim().isEmpty()) {
            return badRequest("商品类型不能为空");
        }
        
        // 2.1 验证详情类型不能为空
        if (detailType == null || detailType.trim().isEmpty()) {
            return badRequest("商品详情类型不能为空");
        }
        
        // 3. 验证主营规格不能为空
        if (specifications == null || specifications.isEmpty()) {
            return badRequest("主营规格不能为空");
        }
        
        // 4. 验证仅有1个默认规格
        int defaultSpecCount = 0;
        for (Map<String, Object> spec : specifications) {
            Object defaultObj = spec.get("default");
            if (defaultObj != null) {
                if (defaultObj instanceof Boolean) {
                    if ((Boolean) defaultObj) {
                        defaultSpecCount++;
                    }
                } else if (defaultObj instanceof String) {
                    if ("true".equalsIgnoreCase(((String) defaultObj).trim())) {
                        defaultSpecCount++;
                    }
                }
            }
        }
        if (defaultSpecCount != 1) {
            return badRequest("必须且只能有1个默认规格");
        }
        
        // 5. 验证所有规格的price和price1必须大于0.01
        for (Map<String, Object> spec : specifications) {
            // 验证price（必填）
            Object priceObj = spec.get("price");
            BigDecimal price;
            if (priceObj == null) {
                return badRequest("价格不能为空");
            }
            if (priceObj instanceof Number) {
                price = BigDecimal.valueOf(((Number) priceObj).doubleValue());
            } else if (priceObj instanceof String) {
                String priceStr = ((String) priceObj).trim();
                if (priceStr.isEmpty()) {
                    return badRequest("价格不能为空");
                }
                try {
                    price = new BigDecimal(priceStr);
                } catch (NumberFormatException e) {
                    return badRequest("价格格式不正确");
                }
            } else {
                return badRequest("价格格式不正确");
            }
            if (price.compareTo(new BigDecimal("0")) <= 0) {
                return badRequest("价格必须大于0");
            }
            
            // 验证price1（原价，必填）
            Object price1Obj = spec.get("price1");
            BigDecimal price1Val;
            if (price1Obj == null) {
                return badRequest("原价不能为空");
            }
            if (price1Obj instanceof Number) {
                price1Val = BigDecimal.valueOf(((Number) price1Obj).doubleValue());
            } else if (price1Obj instanceof String) {
                String price1Str = ((String) price1Obj).trim();
                if (price1Str.isEmpty()) {
                    return badRequest("原价不能为空");
                }
                try {
                    price1Val = new BigDecimal(price1Str);
                } catch (NumberFormatException e) {
                    return badRequest("原价格式不正确");
                }
            } else {
                return badRequest("原价格式不正确");
            }
            if (price1Val.compareTo(new BigDecimal("0")) <= 0) {
                return badRequest("原价必须大于0");
            }
        }
        // 6. 验证售后期限大于等于0
        if (afterSalesDays < 0) {
            return badRequest("售后期限必须大于等于0");
        }
        
        // 验证通过
        return null;
    }

    // 提交参数错误响应
    private ResponseEntity<Map<String, Object>> badRequest(String message) {
        // 标记当前事务回滚，避免不合法状态被部分提交
        try {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception ignored) {}
         Map<String, Object> errorResponse =new HashMap<>();
         errorResponse.put("code", 400);
         errorResponse.put("error", message);
         return ResponseEntity.status(HttpStatus.BAD_REQUEST)
             .contentType(MediaType.APPLICATION_JSON)
             .body(errorResponse);
    }

}