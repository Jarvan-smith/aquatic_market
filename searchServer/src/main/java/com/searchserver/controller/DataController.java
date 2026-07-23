package com.searchserver.controller;

import com.searchserver.DataImporter;
import com.searchserver.IndexManager;
import com.searchserver.Config;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.searchserver.dto.ProductSimpleDTO;

@RestController
@RequestMapping("/data")
public class DataController {
    private static final Logger logger = LoggerFactory.getLogger(DataController.class);
    
    private final DataImporter dataImporter;
    private final IndexManager indexManager;
    private final Config config;
    
    @Autowired
    public DataController(DataImporter dataImporter, IndexManager indexManager, Config config) {
        this.dataImporter = dataImporter;
        this.indexManager = indexManager;
        this.config = config;
    }
    
    /**
     * 接收单个文档数据
     */
    @PostMapping("/product/create")
    public ResponseEntity<Map<String, Object>> addDocument(
            @RequestBody Map<String, Object> document) {
        try {
            System.out.println("document:"+document);
            
            // 验证请求体中是否包含DTO对象
            Object dtoObj = document.get("DTO");
            if (dtoObj == null || !(dtoObj instanceof Map)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "status", "error",
                        "message", "请求体中必须包含DTO对象"
                ));
            }
            
            Map<String, Object> dto = (Map<String, Object>) dtoObj;
            
            // 验证DTO中是否包含id属性且不为空
            Object idObj = dto.get("id");
            if (idObj == null || (idObj instanceof String && ((String)idObj).trim().isEmpty())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "status", "error",
                        "message", "请求体的DTO中必须包含非空的id属性"
                ));
            }
            
            // 使用DTO中的id属性作为索引名
            String targetIndexName = "product";
            String documentId = idObj.toString();
            logger.info("接收单个文档数据，目标索引: {}", targetIndexName);
            
            // 为单个文档创建一个包含一个元素的批次并导入
            // 直接使用DTO对象作为文档，而不是整个document对象
            List<Map<String, Object>> batch = List.of(dto);
            indexManager.addDocuments(targetIndexName, batch);
            
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "文档添加成功",
                    "documentId", documentId
            ));
        } catch (Exception e) {
            logger.error("添加文档失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
  
    @PostMapping("/product/update")
    public ResponseEntity<Map<String, Object>> updateDocument(
        @RequestBody Map<String, Object> document) {
        try {
            System.out.println("document:"+document);
            
            // 验证请求体中是否包含DTO对象
            Object dtoObj = document.get("DTO");
            if (dtoObj == null || !(dtoObj instanceof Map)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "status", "error",
                        "message", "请求体中必须包含DTO对象"
                ));
            }
            
            Map<String, Object> dto = (Map<String, Object>) dtoObj;
            
            // 验证DTO中是否包含id属性且不为空
            Object idObj = dto.get("id");
            if (idObj == null || (idObj instanceof String && ((String)idObj).trim().isEmpty())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "status", "error",
                        "message", "请求体的DTO中必须包含非空的id属性"
                ));
            }
            
            // 固定使用"product"作为索引名称，与创建和删除接口保持一致
            String targetIndexName = "product";
            String documentId = idObj.toString();
            logger.info("更新索引 '{}' 中的文档ID '{}'", targetIndexName, documentId);
            
            List<Map<String, Object>> batch = List.of(dto);
            indexManager.updateDocument(targetIndexName, batch);
            
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "文档更新成功",
                    "documentId", idObj
            ));
        } catch (Exception e) {
            logger.error("更新文档失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
            
            // 使用DTO中的id属性作为索引名    
    /**
     * 获取索引统计信息
     */
    @GetMapping("/index/stats")
    public ResponseEntity<Map<String, Object>> getIndexStats(
            @RequestParam(required = false) String indexName) {
        try {
            String targetIndexName = indexName != null ? indexName : config.getDefaultIndexName();
            logger.info("获取索引统计信息: {}", targetIndexName);
            
            Map<String, Object> stats = indexManager.getIndexStats(targetIndexName);
            
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "stats", stats
            ));
        } catch (Exception e) {
            logger.error("获取索引统计失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
    
    /**
     * 删除单个文档（不删除整个索引）
     */
    @PostMapping("/product/delete")
    public ResponseEntity<Map<String, Object>> deleteDocument(
            @RequestBody(required = true) Map<String, String> requestBody) {
        try {
            // 验证请求体不为空且包含documentId参数
            if (requestBody == null || !requestBody.containsKey("documentId") || requestBody.get("documentId") == null || requestBody.get("documentId").trim().isEmpty()) {
                logger.warn("请求缺少必需的documentId参数");
                return ResponseEntity.badRequest()
                        .body(Map.of("status", "error", "message", "缺少必需的documentId参数"));
            }
            
            // 固定使用"product"作为索引名称
            String indexName = "product";
            String documentId = requestBody.get("documentId").trim();
            logger.info("删除索引 '{}' 中的文档ID '{}'", indexName, documentId);
            
            // 使用indexManager删除单个文档
            indexManager.deleteDocument(indexName, documentId);
            
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "文档删除成功",
                    "documentId", documentId
            ));
        } catch (Exception e) {
            logger.error("删除文档失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
    
    
    /**
     * 产品搜索接口 - 根据keywords返回ProductSimpleDTO分页列表
     * keywords匹配范围：productName、lab_keys、lab_values、lab_pairs
     * 注意：该接口现在会对所有可用索引进行搜索并合并结果
     */
    @PostMapping("/product/search")
    public ResponseEntity<Map<String, Object>> productSearch(
            @RequestBody Map<String, Object> requestBody) {
        // 打印requestBody中的所有属性
        logger.info("接收到的请求体属性: {}", requestBody);
        
        // 从请求体中获取参数，设置默认值
        String keywords = requestBody.getOrDefault("keyWords", "").toString();
        String productType = requestBody.getOrDefault("productType", "").toString();
        String detailType = requestBody.getOrDefault("detailType", "").toString();
        Integer limit = requestBody.containsKey("limit") ? Integer.valueOf(requestBody.get("limit").toString()) : 6;
        Integer offset = requestBody.containsKey("offset") ? Integer.valueOf(requestBody.get("offset").toString()) : 0;
        String sortType = requestBody.getOrDefault("sortType", "").toString();
        
        if (sortType == null || sortType.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("status", "error", "message", "缺少必需的sortType参数"));
        }        
        try {
            logger.info("产品搜索请求 - 关键词: {}, 产品类型: {}, 详细类型: {}, 限制: {}, 偏移: {}", 
                    keywords, productType, detailType, limit, offset);
            
            // 构建过滤条件
            StringBuilder filterBuilder = new StringBuilder();
            
            // 根据productType和detailType构建过滤规则
            if (!productType.isEmpty() || !detailType.isEmpty()) {
                boolean hasFilter = false;
                
                if (!productType.isEmpty()) {
                    filterBuilder.append("productType = '").append(productType).append("'");
                    hasFilter = true;
                }
                
                if (!detailType.isEmpty()) {
                    if (hasFilter) {
                        filterBuilder.append(" AND ");
                    }
                    filterBuilder.append("detailType = '").append(detailType).append("'");
                    hasFilter = true;
                }
            }
            
            String filter = filterBuilder.length() > 0 ? filterBuilder.toString() : null;
            logger.info("构建的过滤条件: {}", filter);
            
            // 只对"product"索引执行搜索
            List<Map<String, Object>> allSearchResults = new ArrayList<>();
            int totalHits = 0;
            
            try {
                String targetIndex = "product";
                logger.info("对索引 {} 执行搜索", targetIndex);
                Map<String, Object> indexResult = indexManager.searchByQuery(targetIndex, keywords, filter, limit, offset);
                allSearchResults.add(indexResult);
                
                // 计算总命中数
                if (indexResult.containsKey("estimatedTotalHits")) {
                    Object hitsObj = indexResult.get("estimatedTotalHits");
                    if (hitsObj instanceof Number) {
                        totalHits = ((Number) hitsObj).intValue();
                    }
                } else if (indexResult.containsKey("hits") && indexResult.get("hits") instanceof List) {
                    totalHits = ((List<?>) indexResult.get("hits")).size();
                }
            } catch (Exception e) {
                logger.warn("在索引 product 上搜索失败: {}", e.getMessage());
            }
            
            // 合并搜索结果，创建一个包含所有结果的综合对象
            Map<String, Object> searchResult = new HashMap<>();
            List<Object> allHits = new ArrayList<>();
            
            // 收集所有hits
            for (Map<String, Object> result : allSearchResults) {
                if (result.containsKey("hits") && result.get("hits") instanceof List) {
                    List<?> hitsList = (List<?>) result.get("hits");
                    allHits.addAll(hitsList);
                    logger.debug("搜索结果hits数量: {}", hitsList.size());
                }
            }
            
            // 转换所有搜索结果为ProductSimpleDTO列表
            List<ProductSimpleDTO> productList = new ArrayList<>();
            for (Object hit : allHits) {
                if (hit instanceof Map) {
                    Map<?, ?> hitMap = (Map<?, ?>) hit;
                    ProductSimpleDTO dto = new ProductSimpleDTO();
                    dto.setId(hitMap.get("id") != null ? hitMap.get("id").toString() : null);
                    dto.setProductType(hitMap.get("productType") != null ? hitMap.get("productType").toString() : null);
                    dto.setDetailType(hitMap.get("detailType") != null ? hitMap.get("detailType").toString() : null);
                    dto.setProductStatus(hitMap.get("productStatus") != null ? hitMap.get("productStatus").toString() : null);
                    dto.setImageUrl(hitMap.get("imageUrl") != null ? hitMap.get("imageUrl").toString() : null);
                    dto.setProductName(hitMap.get("productName") != null ? hitMap.get("productName").toString() : null);
                    
                    // 处理价格字段 - 转换为BigDecimal
                    try {
                        if (hitMap.get("price") instanceof Number) {
                            dto.setPrice(BigDecimal.valueOf(((Number) hitMap.get("price")).doubleValue()));
                        } else if (hitMap.get("price") instanceof String) {
                            dto.setPrice(new BigDecimal(hitMap.get("price").toString()));
                        }
                    } catch (Exception e) {
                        logger.warn("价格转换错误: {}", e.getMessage());
                    }
                    
                    // 处理销量字段 - 转换为Integer
                    try {
                        if (hitMap.get("sales") instanceof Number) {
                            dto.setSales(((Number) hitMap.get("sales")).intValue());
                        } else if (hitMap.get("sales") instanceof String) {
                            dto.setSales(Integer.parseInt(hitMap.get("sales").toString()));
                        }
                    } catch (Exception e) {
                        logger.warn("销量转换错误: {}", e.getMessage());
                    }
                    
                    dto.setRoleType(hitMap.get("roleType") != null ? hitMap.get("roleType").toString() : null);
                    dto.setDetailType(hitMap.get("detailType") != null ? hitMap.get("detailType").toString() : null);
                    productList.add(dto);
                }
            }
            
            // 根据sortType进行排序
            if (sortType != null && !sortType.trim().isEmpty()) {
                switch (sortType) {
                    case "orderbyprice":
                        // 按价格从低到高排序
                        Collections.sort(productList, (a, b) -> {
                            if (a.getPrice() == null && b.getPrice() == null) return 0;
                            if (a.getPrice() == null) return 1;
                            if (b.getPrice() == null) return -1;
                            return a.getPrice().compareTo(b.getPrice());
                        });
                        break;
                    case "orderbysales":
                        // 按销量从高到低排序
                        Collections.sort(productList, (a, b) -> {
                            if (a.getSales() == null && b.getSales() == null) return 0;
                            if (a.getSales() == null) return 1;
                            if (b.getSales() == null) return -1;
                            return b.getSales().compareTo(a.getSales());
                        });
                        break;
                }
            }
            
            // 使用实际的产品列表大小作为总命中数
            // 这样可以确保分页信息的准确性
            totalHits = productList.size();
            logger.debug("使用实际产品数量作为总命中数: {}", totalHits);
            
            // 对排序后的结果进行分页处理
            int start = Math.min(offset, productList.size());
            int end = Math.min(start + limit, productList.size());
            List<ProductSimpleDTO> pagedProductList = start < end ? productList.subList(start, end) : new ArrayList<>();
            
            searchResult.put("hits", allHits);
            searchResult.put("estimatedTotalHits", totalHits);
            
            // 构建响应
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("data", pagedProductList);
            
            // 添加分页信息
            Map<String, Object> pagination = new HashMap<>();
            pagination.put("limit", limit);
            pagination.put("offset", offset);
            pagination.put("total", totalHits);
            response.put("pagination", pagination);
            

            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("产品搜索失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
    
    // /**
    //  * 获取关键词建议
    //  * @param q 查询关键词
    //  * @return 关键词建议列表
    //  */
    // @GetMapping("/suggestions")
    // public ResponseEntity<Map<String, Object>> getSuggestions(@RequestParam(required = false, defaultValue = "") String q) {
    //     try {
    //         // 空查询返回400错误
    //         if (q == null || q.trim().isEmpty()) {
    //             logger.warn("收到空查询请求，返回400错误");
    //             return ResponseEntity.badRequest()
    //                     .body(Map.of("status", "error", "message", "查询关键词不能为空"));
    //         }
            
    //         logger.info("获取关键词建议，查询: {}", q);
            
    //         // 调用IndexManager获取关键词建议
    //         List<String> suggestions = indexManager.getKeywordSuggestions(q);
            
    //         // 构建响应
    //         Map<String, Object> response = new HashMap<>();
    //         response.put("status", "success");
    //         response.put("query", q);
    //         response.put("suggestions", suggestions);
            
    //         return ResponseEntity.ok(response);
    //     } catch (Exception e) {
    //         logger.error("获取关键词建议失败", e);
    //         return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
    //                 .body(Map.of("status", "error", "message", e.getMessage()));
    //     }
    // }
    
    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        try {
            return ResponseEntity.ok(Map.of(
                    "status", "ok",
                    "message", "Meilisearch服务正常运行",
                    "meilisearchHost", config.getMeilisearchHost()
            ));
        } catch (Exception e) {
            logger.error("健康检查失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", "服务异常"));
        }
    }
}