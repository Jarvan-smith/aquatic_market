package com.searchserver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.Config;
import com.meilisearch.sdk.Index;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import com.meilisearch.sdk.model.Results;
import com.meilisearch.sdk.model.Settings;
import com.meilisearch.sdk.model.TypoTolerance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class IndexManager {
    private static final Logger logger = LoggerFactory.getLogger(IndexManager.class);
    private final Client client;
    private final com.searchserver.Config searchConfig;
    private final ObjectMapper objectMapper;
    
    public IndexManager(com.searchserver.Config config) {
        this.searchConfig = config;
        this.objectMapper = new ObjectMapper();
        
        // 初始化Meilisearch客户端 - 使用Config对象
        Config meilisearchConfig = new Config(
                config.getMeilisearchHost(),
                config.getMasterKey()
        );
        this.client = new Client(meilisearchConfig);
        
        logger.info("连接到Meilisearch服务器: {}", config.getMeilisearchHost());
    }
    
    /**
     * 获取或创建索引
     */
    public Index getIndex(String indexName) {
        try {
            Index index = client.index(indexName);
            logger.info("索引 '{}' 初始化成功", indexName);
            
            // 自动配置索引设置，确保filterableAttributes被设置
            logger.info("自动配置索引 '{}' 的设置", indexName);
            configureIndexSettings(index, createDefaultSettings());
            
            return index;
        } catch (MeilisearchException e) {
            logger.error("创建或获取索引失败: {}", e.getMessage(), e);
            throw new RuntimeException("索引初始化失败", e);
        }
    }
    
  
    
    /**
     * 配置索引设置
     */
    public void configureIndexSettings(Index index, Map<String, Object> settings) {
        try {
            // 应用索引设置到Meilisearch服务器
            logger.info("应用索引设置配置: {}", settings);
            
            // 使用Meilisearch SDK 0.10.0的Settings模型类
            Settings indexSettings = new Settings();
            
            // 从settings参数或默认值中获取filterableAttributes
            String[] filterableAttributes;
            if (settings != null && settings.containsKey("filterableAttributes") && settings.get("filterableAttributes") instanceof List) {
                List<String> attributesList = (List<String>) settings.get("filterableAttributes");
                filterableAttributes = attributesList.toArray(new String[0]);
            } else {
                // 默认值，确保包含roleType
                filterableAttributes = new String[]{"roleType", "productStatus", "lab_pairs", "productType", "detailType"};
            }
            indexSettings.setFilterableAttributes(filterableAttributes);
            logger.info("设置可过滤属性: {}", Arrays.toString(filterableAttributes));
            
            // 设置可排序属性
            String[] sortableAttributes;
            if (settings != null && settings.containsKey("sortableAttributes") && settings.get("sortableAttributes") instanceof List) {
                List<String> attributesList = (List<String>) settings.get("sortableAttributes");
                sortableAttributes = attributesList.toArray(new String[0]);
            } else {
                sortableAttributes = new String[]{"price", "sales"};
            }
            indexSettings.setSortableAttributes(sortableAttributes);
            logger.info("设置可排序属性: {}", Arrays.toString(sortableAttributes));
            
            // 设置可搜索属性
            String[] searchableAttributes;
            if (settings != null && settings.containsKey("searchableAttributes") && settings.get("searchableAttributes") instanceof List) {
                List<String> attributesList = (List<String>) settings.get("searchableAttributes");
                searchableAttributes = attributesList.toArray(new String[0]);
            } else {
                searchableAttributes = new String[]{"productName", "lab_pairs", "lab_values", "lab_keys"};
            }
            indexSettings.setSearchableAttributes(searchableAttributes);
            logger.info("设置可搜索属性: {}", Arrays.toString(searchableAttributes));
            
            // 设置distinctAttribute
            indexSettings.setDistinctAttribute("id");
            logger.info("设置distinctAttribute: id");
            
            // 更新索引设置
            index.updateSettings(indexSettings);
            logger.info("索引设置应用成功");
            
            // 添加短暂延迟，确保设置有足够时间生效
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            // 获取设置，验证是否成功应用
            try {
                Settings currentSettings = index.getSettings();
                logger.info("验证索引设置: filterableAttributes = {}, sortableAttributes = {}, searchableAttributes = {}", 
                           Arrays.toString(currentSettings.getFilterableAttributes()),
                           Arrays.toString(currentSettings.getSortableAttributes()),
                           Arrays.toString(currentSettings.getSearchableAttributes()));
                            
                // 检查roleType是否在filterableAttributes中
                boolean roleTypeFilterable = false;
                if (currentSettings.getFilterableAttributes() != null) {
                    for (String attr : currentSettings.getFilterableAttributes()) {
                        if (attr.equals("roleType")) {
                            roleTypeFilterable = true;
                            break;
                        }
                    }
                }
                
                if (!roleTypeFilterable) {
                    logger.error("ERROR: roleType属性仍然不是可过滤的！请检查Meilisearch服务器配置。");
                    // 尝试重新设置一次
                    logger.info("尝试重新设置filterableAttributes");
                    indexSettings.setFilterableAttributes(filterableAttributes);
                    index.updateSettings(indexSettings);
                    logger.info("重新设置filterableAttributes成功");
                    
                    // 再次延迟并验证
                    Thread.sleep(500);
                    currentSettings = index.getSettings();
                    logger.info("重新验证索引设置: filterableAttributes = {}", 
                               Arrays.toString(currentSettings.getFilterableAttributes()));
                } else {
                    logger.info("验证成功: roleType是可过滤属性");
                }
                
            } catch (Exception e) {
                logger.error("验证索引设置失败: {}", e.getMessage());
            }
            
        } catch (Exception e) {
            logger.error("索引设置处理失败: {}", e.getMessage(), e);
            logger.warn("索引设置处理失败，但程序将继续运行");
        }
    }
    
    /**
     * 配置索引（供Controller使用）
     */
    public void configureIndex(String indexName, Map<String, Object> settings) {
        Index index = getIndex(indexName);
        if (settings == null) {
            settings = createDefaultSettings();
        }
        configureIndexSettings(index, settings);
    }
    
    /**
     * 获取所有可用的索引名称
     * 使用Meilisearch客户端API获取所有索引，而不是通过扫描文件系统
     * 如果官方客户端API失败，尝试使用直接HTTP请求作为备用方案
     */
    public List<String> getAllIndexes() {
        try {
            return fetchIndexesViaHttp();
        } catch (Exception e) {
            logger.error("获取索引列表失败: {}", e.getMessage(), e);
            // 出错时返回默认索引
            List<String> defaultIndex = new ArrayList<>();
            defaultIndex.add(searchConfig.getDefaultIndexName());
            return defaultIndex;
        }
    }
    
    /**
     * 通过直接HTTP请求获取索引列表，作为官方客户端API的备用方案
     */
    private List<String> fetchIndexesViaHttp() {
        List<String> indexNames = new ArrayList<>();
        try {
            // 使用OkHttp3发送HTTP请求
            okhttp3.OkHttpClient httpClient = new okhttp3.OkHttpClient.Builder()
                    .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                    .build();
            
            // 构建请求
            okhttp3.Request.Builder requestBuilder = new okhttp3.Request.Builder()
                    .url(searchConfig.getMeilisearchHost() + "/indexes")
                    .get();
            
            // 添加认证头 - 修复授权设置以正确处理随机UID的索引
            String masterKey = searchConfig.getMasterKey();
            if (masterKey != null && !masterKey.isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + masterKey);
            }
            
            okhttp3.Request request = requestBuilder.build();
            
            // 发送请求
            try (okhttp3.Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    
                    // 解析JSON响应
                    com.fasterxml.jackson.databind.JsonNode rootNode = objectMapper.readTree(responseBody);
                    // 检查是否有results字段（新版Meilisearch API格式）
                    if (rootNode.has("results")) {
                        com.fasterxml.jackson.databind.JsonNode resultsNode = rootNode.get("results");
                        if (resultsNode.isArray()) {
                            for (com.fasterxml.jackson.databind.JsonNode node : resultsNode) {
                                if (node.has("uid")) {
                                    String uid = node.get("uid").asText();
                                    if (uid != null && !uid.isEmpty()) {
                                        indexNames.add(uid);
                                    }
                                }
                            }
                        }
                    } else if (rootNode.isArray()) {
                        // 兼容旧版API格式（直接返回索引数组）
                        for (com.fasterxml.jackson.databind.JsonNode node : rootNode) {
                            if (node.has("uid")) {
                                String uid = node.get("uid").asText();
                                if (uid != null && !uid.isEmpty()) {
                                    indexNames.add(uid);
                                }
                            }
                        }
                    }
                    logger.debug("HTTP响应内容: {}", responseBody);
                    
                    logger.info("通过HTTP请求获取到 {} 个索引", indexNames.size());
                } else {
                    logger.warn("HTTP请求获取索引失败，状态码: {}", response.code());
                }
            }
            
            // 如果没有找到索引，添加默认索引
            if (indexNames.isEmpty()) {
                indexNames.add(searchConfig.getDefaultIndexName());
                logger.info("未找到索引，使用默认索引: {}", indexNames);
            }
            
        } catch (Exception e) {
            logger.error("通过HTTP请求获取索引失败: {}", e.getMessage(), e);
            // 失败时返回默认索引
            indexNames.clear();
            indexNames.add(searchConfig.getDefaultIndexName());
        }
        
        return indexNames;
    }
    
    public void addDocuments(String indexName, List<Map<String, Object>> documents) {
        try {
            Index index = getIndex(indexName);
            String documentsJson = objectMapper.writeValueAsString(documents);
            index.addDocuments(documentsJson);
            logger.info("成功添加 {} 条文档到索引 '{}'", documents.size(), indexName);
        } catch (MeilisearchException e) {
            logger.error("添加文档失败: {}", e.getMessage(), e);
            throw new RuntimeException("文档添加失败", e);
        } catch (IOException e) {
            logger.error("序列化文档失败: {}", e.getMessage(), e);
            throw new RuntimeException("文档序列化错误", e);
        }
    }
    
    /**
     * 搜索查询（供Controller使用）
     */
    public Map<String, Object> searchByQuery(String indexName, String query, String filter, Integer limit, Integer offset) {
        Index index = getIndex(indexName);
        
        // 特殊检查：如果过滤条件包含roleType，确保它是可过滤的
        if (filter != null && filter.contains("roleType")) {
            try {
                Settings currentSettings = index.getSettings();
                boolean roleTypeFilterable = false;
                
                if (currentSettings.getFilterableAttributes() != null) {
                    for (String attr : currentSettings.getFilterableAttributes()) {
                        if (attr.equals("roleType")) {
                            roleTypeFilterable = true;
                            break;
                        }
                    }
                }
                
                if (!roleTypeFilterable) {
                    logger.warn("检测到roleType不在filterableAttributes中，正在重新配置索引...");
                    // 重新配置索引设置
                    configureIndexSettings(index, createDefaultSettings());
                }
            } catch (Exception e) {
                logger.error("检查roleType可过滤性失败: {}", e.getMessage());
                // 继续执行，搜索可能会失败，但我们已经尽力了
            }
        }
        
        // 对于所有角色，都获取完整结果集以便在Controller端进行统一的排序和分页
    // 这样可以确保排序结果的正确性和分页的准确性
    logger.debug("获取完整结果集以便在Controller端进行排序和分页");
    return search(index, query, filter, Integer.MAX_VALUE, 0);
    }
    
    /**
     * 优化的搜索方法 - 支持roleType过滤和标签搜索
     */
    public Map<String, Object> optimizedSearch(String indexName, String query, String roleType, List<String> tags, 
                                            String sortBy, String sortOrder, Integer limit, Integer offset) {
        Index index = getIndex(indexName);
        
        try {
            // 构建查询条件
            StringBuilder fullQuery = new StringBuilder();
            if (query != null && !query.trim().isEmpty()) {
                fullQuery.append(query);
            }
            
            // 构建过滤条件
            StringBuilder filterBuilder = new StringBuilder();
            
            // 添加roleType过滤
            if (roleType != null && !roleType.trim().isEmpty()) {
                filterBuilder.append("roleType = '").append(roleType).append("'");
            }
            
            // 添加标签过滤
            if (tags != null && !tags.isEmpty()) {
                if (filterBuilder.length() > 0) {
                    filterBuilder.append(" AND ");
                }
                filterBuilder.append("( ");
                for (int i = 0; i < tags.size(); i++) {
                    if (i > 0) {
                        filterBuilder.append(" OR ");
                    }
                    filterBuilder.append("lab_pairs = '").append(tags.get(i)).append("'");
                }
                filterBuilder.append(" )");
            }
            
            String filter = filterBuilder.length() > 0 ? filterBuilder.toString() : null;
            
            // 执行搜索
            return search(index, fullQuery.toString(), filter, limit, offset);
        } catch (Exception e) {
            logger.error("优化搜索失败: {}", e.getMessage(), e);
            throw new RuntimeException("优化搜索操作失败", e);
        }
    }
    
    /**
     * 创建默认索引设置 - 针对产品数据模型优化
     */
    public Map<String, Object> createDefaultSettings() {
        Map<String, Object> settings = new HashMap<>();
        
        // 配置可搜索的属性 - 根据用户需求设置关键字匹配范围
        List<String> searchableAttributes = new ArrayList<>();
        searchableAttributes.add("productName"); // 产品名称作为主要搜索字段
        searchableAttributes.add("lab_pairs");  // 标签对("毛重=500g")作为精确匹配
        searchableAttributes.add("lab_values"); // 标签值("500g", "xl")
        searchableAttributes.add("lab_keys");   // 标签键("毛重", "尺寸")
        settings.put("searchableAttributes", searchableAttributes);

        // 配置可过滤的属性 - 用于精确过滤
        List<String> filterableAttributes = new ArrayList<>();
        filterableAttributes.add("roleType");       // 用户要求的过滤范围
        filterableAttributes.add("productStatus");  // 产品状态也适合过滤
        filterableAttributes.add("lab_pairs");      // 标签对也适合精确过滤
        filterableAttributes.add("productType");    // 产品类型
        filterableAttributes.add("detailType");     // 详细类型
        settings.put("filterableAttributes", filterableAttributes);

        // 配置排序属性 - 用于结果排序
        List<String> sortableAttributes = new ArrayList<>();
        sortableAttributes.add("price");    // 价格排序
        sortableAttributes.add("sales");    // 销量排序
        settings.put("sortableAttributes", sortableAttributes);
        
        // 配置搜索行为 - 提升搜索体验
        Map<String, Object> searchRules = new HashMap<>();
        searchRules.put("typoTolerance", true);         // 容忍拼写错误
        searchRules.put("minWordSizeForApprox1", 2);    // 降低阈值，2个字符以上允许1个拼写错误
        searchRules.put("minWordSizeForApprox2", 5);    // 降低阈值，5个字符以上允许2个拼写错误
        searchRules.put("prefixSearch", true);          // 启用前缀匹配，支持"毛"匹配"毛重"
        searchRules.put("distinctAttribute", "id");    // 确保结果中每个产品只出现一次
        settings.put("searchRules", searchRules);
        
        return settings;
    }
    
    /**
     * 搜索文档 - 支持过滤、分页、关键词建议和纠错
     */
    public Map<String, Object> search(Index index, String query, String filter, Integer limit, Integer offset) {
        try {
                // 创建搜索参数
                Map<String, Object> searchParams = new HashMap<>();
                
                // 设置查询参数
                if (query != null && !query.trim().isEmpty()) {
                    searchParams.put("q", query);
                } else {
                    searchParams.put("q", "");
                }
                
                // 设置过滤条件
                if (filter != null && !filter.trim().isEmpty()) {
                    searchParams.put("filter", filter);
                }
                
                // 设置分页参数
                if (limit != null) {
                    searchParams.put("limit", limit);
                } else {
                    searchParams.put("limit", 10);
                }
                if (offset != null) {
                    searchParams.put("offset", offset);
                } else {
                    searchParams.put("offset", 0);
                }
                
                // 启用关键词建议和纠错
                searchParams.put("showMatchesPosition", true);
                searchParams.put("showRankingScore", true);
                
                // 执行搜索 - 传递所有搜索参数
                String resultJson;
                Map<String, Object> result;
                
                try {
                    // 创建SearchRequest对象
                    com.meilisearch.sdk.SearchRequest searchRequest = new com.meilisearch.sdk.SearchRequest();
                    
                    // 设置查询字符串
                    searchRequest.setQ((String) searchParams.get("q"));
                    
                    // 设置过滤条件
                    if (searchParams.containsKey("filter")) {
                        // 过滤条件需要是String数组
                        String filterString = (String) searchParams.get("filter");
                        searchRequest.setFilter(new String[]{filterString});
                    }
                    
                    // 设置分页参数
                    searchRequest.setLimit((Integer) searchParams.get("limit"));
                    searchRequest.setOffset((Integer) searchParams.get("offset"));
                    
                    // 执行搜索
                    resultJson = objectMapper.writeValueAsString(index.search(searchRequest));
                    result = objectMapper.readValue(resultJson, Map.class);
                    
                    // 手动添加过滤和分页信息到结果中
                    if (filter != null && !filter.trim().isEmpty()) {
                        result.put("appliedFilter", filter);
                    }
                    result.put("limit", searchParams.get("limit"));
                    result.put("offset", searchParams.get("offset"));
                } catch (Exception e) {
                    // 处理可能的异常
                    logger.error("Search execution failed: " + e.getMessage(), e);
                    // 返回空结果集
                    result = new HashMap<>();
                    result.put("hits", new ArrayList<>());
                    result.put("totalHits", 0);
                }
            
            // 添加关键词相关信息到结果中
            Map<String, Object> keywordsInfo = new HashMap<>();
            keywordsInfo.put("originalQuery", query);
            logger.info("添加关键词信息到结果，原始查询: {}", query);
            
            // 检查是否有自动纠错过的查询
            if (result.containsKey("query") && result.get("query") instanceof String) {
                String correctedQuery = (String) result.get("query");
                if (!correctedQuery.equals(query)) {
                    keywordsInfo.put("correctedQuery", correctedQuery);
                    logger.info("检测到自动纠错: {}", correctedQuery);
                }
            }
            
            // 提取关键词建议（这里需要从结果中分析得出，简单实现为从搜索结果中提取相关词）
            List<String> suggestions = extractKeywordSuggestions(result, query);
            logger.info("提取到的关键词建议数量: {}", suggestions.size());
            logger.info("提取到的关键词建议: {}", suggestions);
            keywordsInfo.put("suggestions", suggestions);
            
            // 添加keywordsInfo到结果中
            result.put("keywordsInfo", keywordsInfo);
            logger.info("成功添加关键词信息到结果中");
            
            return result;
        } catch (Exception e) {
            logger.error("搜索失败: {}", e.getMessage(), e);
            throw new RuntimeException("搜索操作失败", e);
        }
    }
    
    /**
     * 从搜索结果中提取关键词建议
     */
    private List<String> extractKeywordSuggestions(Map<String, Object> searchResult, String originalQuery) {
        List<String> suggestions = new ArrayList<>();
        
        try {
            // 添加调试日志
            logger.info("开始提取关键词建议，原始查询: {}", originalQuery);
            
            // 预定义的中文关键词映射表，针对常见单字符查询提供更广泛的建议
            Map<String, List<String>> predefinedSuggestions = new HashMap<>();
            predefinedSuggestions.put("毛", Arrays.asList("毛重", "毛衣", "毛巾", "毛笔", "毛发", "毛绒", "毛毯", "毛利"));
            predefinedSuggestions.put("水", Arrays.asList("水产", "水果", "水位", "水分", "水壶", "水管", "水稻", "水杯"));
            predefinedSuggestions.put("电", Arrays.asList("电器", "电池", "电源", "电视", "电脑", "电路", "电机", "电信"));
            predefinedSuggestions.put("木", Arrays.asList("木材", "木箱", "木板", "木头", "木匠", "木棍", "木屋", "木马"));
            predefinedSuggestions.put("金", Arrays.asList("金属", "金额", "金融", "金色", "金币", "金矿", "金刚", "金牌"));
            predefinedSuggestions.put("铁", Arrays.asList("钢铁", "铁路", "铁丝", "铁板", "铁钉", "铁锹", "铁盒", "铁塔"));
            predefinedSuggestions.put("皮", Arrays.asList("皮鞋", "皮带", "皮革", "皮球", "皮肤", "皮衣", "皮具", "皮箱"));
            predefinedSuggestions.put("布", Arrays.asList("布料", "布鞋", "布袋", "画布", "布景", "布局", "布料", "布衣"));
            predefinedSuggestions.put("纸", Arrays.asList("纸张", "纸箱", "纸盒", "纸币", "纸巾", "纸杯", "纸卷", "纸浆"));
            predefinedSuggestions.put("石", Arrays.asList("石头", "石油", "石材", "石膏", "石灰", "石板", "石器", "石柱"));
            predefinedSuggestions.put("尺", Arrays.asList("尺寸", "卷尺", "英尺", "英寸", "戒尺", "尺子", "尺规", "尺量"));
            
            // 如果是单字符查询，优先使用预定义的建议
            if (originalQuery != null && originalQuery.length() == 1 && predefinedSuggestions.containsKey(originalQuery)) {
                List<String> preSuggestions = predefinedSuggestions.get(originalQuery);
                suggestions.addAll(preSuggestions);
                logger.info("使用预定义关键词建议: {}", preSuggestions);
            }
            
            // 从搜索结果中提取可能的关键词建议
            if (searchResult.containsKey("hits") && searchResult.get("hits") instanceof List) {
                List<?> hits = (List<?>) searchResult.get("hits");
                Set<String> uniqueSuggestions = new HashSet<>(suggestions); // 包含预定义建议
                
                logger.info("搜索结果数量: {}", hits.size());
                
                // 从结果中提取产品名称作为建议
                for (Object hit : hits) {
                    if (hit instanceof Map) {
                        Map<?, ?> hitMap = (Map<?, ?>) hit;
                        
                        // 从productName提取关键词建议
                        if (hitMap.containsKey("productName") && hitMap.get("productName") instanceof String) {
                            String productName = (String) hitMap.get("productName");
                            logger.info("处理产品名称: {}", productName);
                            // 改进的分词逻辑，支持中文
                            extractChineseKeywords(productName, originalQuery, uniqueSuggestions);
                        }
                        
                        // 从lab_keys提取关键词建议
                        if (hitMap.containsKey("lab_keys") && hitMap.get("lab_keys") instanceof String) {
                            String labKeys = (String) hitMap.get("lab_keys");
                            logger.info("处理标签键: {}", labKeys);
                            // 处理lab_keys，可能包含多个键值用逗号分隔
                            if (labKeys != null && !labKeys.isEmpty()) {
                                String[] keys = labKeys.split(",");
                                for (String key : keys) {
                                    key = key.trim();
                                    if (!key.isEmpty() && 
                                        (originalQuery == null || key.contains(originalQuery))) {
                                        // 移除大小写忽略，对中文更友好
                                        uniqueSuggestions.add(key);
                                        logger.info("添加标签键建议: {}", key);
                                    }
                                }
                            }
                        }
                        
                        // 从lab_pairs提取关键词建议，特别处理键部分
                        if (hitMap.containsKey("lab_pairs") && hitMap.get("lab_pairs") instanceof String) {
                            String labPairs = (String) hitMap.get("lab_pairs");
                            logger.info("处理标签对: {}", labPairs);
                            if (labPairs != null && !labPairs.isEmpty()) {
                                // 处理可能的多个键值对，如 "毛重=500g,尺寸=XL"
                                String[] pairs = labPairs.split(",");
                                for (String pair : pairs) {
                                    pair = pair.trim();
                                    if (pair.contains("=")) {
                                        int eqIndex = pair.indexOf("=");
                                        // 提取键部分，如"毛重"
                                        String keyPart = pair.substring(0, eqIndex).trim();
                                        // 对于单个字符查询，放宽匹配条件，只要包含查询字符就添加
                                        if (!keyPart.isEmpty() && 
                                            (originalQuery == null || keyPart.contains(originalQuery))) {
                                            uniqueSuggestions.add(keyPart);
                                            logger.info("添加标签对键部分建议: {}", keyPart);
                                        }
                                        // 提取值部分，如"500g"
                                        String valuePart = pair.substring(eqIndex + 1).trim();
                                        if (!valuePart.isEmpty() && 
                                            (originalQuery == null || valuePart.contains(originalQuery))) {
                                            uniqueSuggestions.add(valuePart);
                                            logger.info("添加标签对值部分建议: {}", valuePart);
                                        }
                                    }
                                }
                            }
                        }
                        
                        // 从lab_values提取关键词建议
                        if (hitMap.containsKey("lab_values") && hitMap.get("lab_values") instanceof String) {
                            String labValues = (String) hitMap.get("lab_values");
                            logger.info("处理标签值: {}", labValues);
                            if (labValues != null && !labValues.isEmpty()) {
                                String[] values = labValues.split(",");
                                for (String value : values) {
                                    value = value.trim();
                                    if (!value.isEmpty() && 
                                        (originalQuery == null || value.contains(originalQuery))) {
                                        uniqueSuggestions.add(value);
                                        logger.info("添加标签值建议: {}", value);
                                    }
                                }
                            }
                        }
                    }
                }
                
                // 限制建议数量
                suggestions = new ArrayList<>(uniqueSuggestions);
                if (suggestions.size() > 10) {
                    suggestions = suggestions.subList(0, 10);
                }
                
                logger.info("生成的关键词建议数量: {}", suggestions.size());
            }
        } catch (Exception e) {
            logger.warn("提取关键词建议失败: {}", e.getMessage(), e);
        }
        
        return suggestions;
    }
    
    /**
     * 提取中文关键词的辅助方法
     */
    private void extractChineseKeywords(String text, String originalQuery, Set<String> suggestions) {
        if (text == null || text.isEmpty()) return;
        
        logger.info("提取中文关键词，文本: {}, 原始查询: {}", text, originalQuery);
        
        // 空格分词作为基础
        String[] words = text.split("\\s+");
        for (String word : words) {
            word = word.trim();
            if (word.isEmpty()) continue;
            
            logger.info("处理词: {}", word);
            
            // 处理整个词，移除大小写敏感比较
            if (originalQuery == null || word.contains(originalQuery)) {
                suggestions.add(word);
            }
            
            // 针对中文的特殊处理
            if (containsChinese(word)) {
                // 对于单字符查询，更灵活地提取子串
                int minLength = (originalQuery != null && originalQuery.length() == 1) ? 1 : 2;
                
                for (int i = 0; i <= word.length() - minLength; i++) {
                    // 尝试不同长度的子串
                    for (int j = i + minLength; j <= Math.min(i + 5, word.length()); j++) {
                        String substring = word.substring(i, j);
                        
                        // 对于单字符查询，只要子串包含该字符就添加
                        if (originalQuery == null || substring.contains(originalQuery)) {
                            // 避免添加原始查询本身（如果长度>=minLength）
                            if (!substring.equals(originalQuery)) {
                                suggestions.add(substring);
                            }
                        }
                    }
                }
            }
        }
    }
    
    // /**
    //  * 获取关键词建议（公共方法，供控制层调用）
    //  * @param query 查询关键词
    //  * @return 关键词建议列表
    //  */
    // public List<String> getKeywordSuggestions(String query) {
    //     try {
    //         logger.info("调用关键词建议API，查询: {}", query);
            
    //         // 对于空查询，返回空列表
    //         if (query == null || query.trim().isEmpty()) {
    //             return new ArrayList<>();
    //         }
            
    //         // 1. 先尝试直接从预定义建议中获取（对于单字符特别有效）
    //         Map<String, List<String>> predefinedSuggestions = new HashMap<>();
    //         predefinedSuggestions.put("毛", Arrays.asList("毛重", "毛衣", "毛巾", "毛笔", "毛发", "毛绒", "毛毯", "毛利"));
    //         predefinedSuggestions.put("水", Arrays.asList("水产", "水果", "水位", "水分", "水壶", "水管", "水稻", "水杯"));
    //         predefinedSuggestions.put("电", Arrays.asList("电器", "电池", "电源", "电视", "电脑", "电路", "电机", "电信"));
    //         predefinedSuggestions.put("木", Arrays.asList("木材", "木箱", "木板", "木头", "木匠", "木棍", "木屋", "木马"));
    //         predefinedSuggestions.put("金", Arrays.asList("金属", "金额", "金融", "金色", "金币", "金矿", "金刚", "金牌"));
    //         predefinedSuggestions.put("铁", Arrays.asList("钢铁", "铁路", "铁丝", "铁板", "铁钉", "铁锹", "铁盒", "铁塔"));
    //         predefinedSuggestions.put("皮", Arrays.asList("皮鞋", "皮带", "皮革", "皮球", "皮肤", "皮衣", "皮具", "皮箱"));
    //         predefinedSuggestions.put("布", Arrays.asList("布料", "布鞋", "布袋", "画布", "布景", "布局", "布料", "布衣"));
    //         predefinedSuggestions.put("纸", Arrays.asList("纸张", "纸箱", "纸盒", "纸币", "纸巾", "纸杯", "纸卷", "纸浆"));
    //         predefinedSuggestions.put("石", Arrays.asList("石头", "石油", "石材", "石膏", "石灰", "石板", "石器", "石柱"));
    //         predefinedSuggestions.put("尺", Arrays.asList("尺寸", "卷尺", "英尺", "英寸", "戒尺", "尺子", "尺规", "尺量"));
            
    //         // 如果是单字符查询且有预定义建议，直接返回
    //         if (query.length() == 1 && predefinedSuggestions.containsKey(query)) {
    //             List<String> suggestions = predefinedSuggestions.get(query);
    //             logger.info("返回预定义关键词建议，数量: {}", suggestions.size());
    //             return suggestions;
    //         }
            
    //         // 2. 对于1个字符以上的关键字，遍历所有索引内的productName进行匹配
    //         if (query.length() > 1) {
    //             logger.info("多字符查询，遍历所有productName进行匹配: {}", query);
    //             List<String> matchedProductNames = new ArrayList<>();
                
    //             try {
    //                 // 使用search方法获取所有产品（空查询）
    //                 Map<String, Object> searchResult = search(index, "", null, 10000, 0);
    //                 List<Map<String, Object>> hits = (List<Map<String, Object>>) searchResult.get("hits");
                    
    //                 if (hits != null) {
    //                     logger.info("开始遍历所有产品，总数量: {}", hits.size());
                        
    //                     // 遍历每个产品，检查productName是否包含查询关键词
    //                     for (Map<String, Object> hit : hits) {
    //                         Object productNameObj = hit.get("productName");
    //                         if (productNameObj instanceof String) {
    //                             String productName = (String) productNameObj;
    //                             // 进行关键词匹配
    //                             if (productName.contains(query)) {
    //                                 matchedProductNames.add(productName);
    //                                 logger.debug("找到匹配的productName: {}", productName);
                                    
    //                                 // 当匹配成功20次时，停止继续匹配
    //                                 if (matchedProductNames.size() >= 20) {
    //                                     logger.info("已达到匹配上限(20个)，停止匹配");
    //                                     break;
    //                                 }
    //                             }
    //                         }
    //                     }
                        
    //                     logger.info("完成productName匹配，找到 {} 个匹配项", matchedProductNames.size());
    //                     return matchedProductNames;
    //                 }
    //             } catch (Exception e) {
    //                 logger.error("获取产品列表失败: {}", e.getMessage(), e);
    //             }
    //         }
            
    //         // 如果没有找到匹配项，返回空列表
    //         logger.info("未找到匹配的关键词建议");
    //         return new ArrayList<>();
    //     } catch (Exception e) {
    //         logger.error("获取关键词建议失败: {}", e.getMessage(), e);
    //         return new ArrayList<>(); // 发生异常时返回空列表
    //     }
    // }
    
    /**
     * 检查字符串是否包含中文字符
     */
    private boolean containsChinese(String text) {
        for (char c : text.toCharArray()) {
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
                Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A) {
                return true;
            }
        }
        return false;
    }
    
    
    /**
     * 获取索引统计信息
     */
    public Map<String, Object> getIndexStats(String indexName) {
        try {
            Index index = getIndex(indexName);
            // 简化实现，返回基本信息
            Map<String, Object> stats = new HashMap<>();
            stats.put("indexName", index.getUid());
            stats.put("documentCount", "unknown");
            logger.info("获取索引统计信息: {}", index.getUid());
            return stats;
        } catch (Exception e) {
            logger.error("获取索引统计信息失败: {}", e.getMessage(), e);
            return new HashMap<>();
        }
    }
    
    /**
     * 删除单条文档记录
     */
    public void deleteDocument(String indexName, String documentId) {
        try {
            Index index = getIndex(indexName);
            index.deleteDocument(documentId);
            logger.info("成功删除文档ID '{}' 从索引 '{}'", documentId, indexName);
        } catch (MeilisearchException e) {
            logger.error("删除文档失败: {}", e.getMessage(), e);
            throw new RuntimeException("文档删除失败", e);
        }
    }

    /**
     * 更新单条文档记录
     * 实现方式：先删除单条旧文档，再添加新文档
     */
    public void updateDocument(String indexName, List<Map<String, Object>> document) {
        try {
            if (document != null && !document.isEmpty()) {
                // 获取文档ID
                Map<String, Object> doc = document.get(0);
                Object idObj = doc.get("id");
                
                if (idObj != null) {
                    String documentId = idObj.toString();
                    // 首先删除单条旧文档
                    deleteDocument(indexName, documentId);
                    logger.info("已删除旧文档ID '{}'，准备添加更新后的文档", documentId);
                }
                
                // 添加更新后的文档
                addDocuments(indexName, document);
                logger.info("成功更新索引 '{}' 中的文档", indexName);
            } else {
                logger.warn("更新文档参数为空，不执行任何操作");
            }
        } catch (Exception e) {
            logger.error("更新文档失败: {}", e.getMessage(), e);
            throw new RuntimeException("文档更新失败", e);
        }
    }
    
    /**
     * 删除索引
     */
    public void deleteIndex(String indexName) {
        try {
            client.deleteIndex(indexName);
            logger.info("索引 '{}' 已删除", indexName);
        } catch (MeilisearchException e) {
            logger.error("删除索引失败: {}", e.getMessage(), e);
        }
    }
}