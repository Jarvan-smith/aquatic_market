package com.searchserver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meilisearch.sdk.Index;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

@Component
public class DataImporter {
    private static final Logger logger = LoggerFactory.getLogger(DataImporter.class);
    private final IndexManager indexManager;
    private final ObjectMapper objectMapper;
    private final SimpleDateFormat dateFormat;
    
    public DataImporter(IndexManager indexManager) {
        this.indexManager = indexManager;
        this.objectMapper = new ObjectMapper();
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    }
    
    /**
     * 从CSV文件导入数据到默认索引
     */
    public void importFromCsv(String csvFilePath) {
        importFromCsv(csvFilePath, null, 1000);
    }
    
    /**
     * 从CSV文件导入数据到指定索引
     */
    public void importFromCsv(String csvFilePath, String indexName, int batchSize) {
        if (!Files.exists(Paths.get(csvFilePath))) {
            logger.error("CSV文件不存在: {}", csvFilePath);
            throw new RuntimeException("CSV文件不存在: " + csvFilePath);
        }
        if(indexName == null || indexName.trim().isEmpty()){
            throw new IllegalArgumentException("索引名称不能为空");
        }
        Index index =  indexManager.getIndex(indexName) ;
        
        // 配置索引设置
        configureIndexForCsv(index, csvFilePath);
        
        List<Map<String, Object>> batch = new ArrayList<>(batchSize);
        AtomicInteger totalCount = new AtomicInteger(0);
        AtomicInteger batchCount = new AtomicInteger(0);
        
        try (CSVParser parser = CSVFormat.DEFAULT.withFirstRecordAsHeader().parse(new FileReader(csvFilePath))) {
            List<String> headers = parser.getHeaderNames();
            logger.info("发现CSV字段: {}", headers);
            
            for (CSVRecord record : parser) {
                Map<String, Object> document = convertRecordToDocument(record, headers);
                batch.add(document);
                totalCount.incrementAndGet();
                
                if (batch.size() >= batchSize) {
                    importBatch(index, batch, batchCount);
                    batch.clear();
                }
            }
            
            // 导入剩余的文档
            if (!batch.isEmpty()) {
                importBatch(index, batch, batchCount);
            }
            
            logger.info("CSV文件导入完成，总共导入 {} 条记录，分 {} 批次处理", totalCount.get(), batchCount.get());
            
        } catch (IOException e) {
            logger.error("读取CSV文件失败: {}", e.getMessage(), e);
            throw new RuntimeException("CSV文件读取错误", e);
        }
    }
    
    /**
     * 批量导入文档
     */
    private void importBatch(Index index, List<Map<String, Object>> batch, AtomicInteger batchCount) {
        try {
            String documentsJson = objectMapper.writeValueAsString(batch);
            index.addDocuments(documentsJson);
            batchCount.incrementAndGet();
            logger.info("成功导入批次 {}，包含 {} 条记录", batchCount.get(), batch.size());
        } catch (MeilisearchException e) {
            logger.error("导入批次失败: {}", e.getMessage(), e);
            throw new RuntimeException("数据导入失败", e);
        } catch (IOException e) {
            logger.error("序列化文档失败: {}", e.getMessage(), e);
            throw new RuntimeException("文档序列化错误", e);
        }
    }
    
    /**
     * 将CSV记录转换为文档对象
     */
    private Map<String, Object> convertRecordToDocument(CSVRecord record, List<String> headers) {
        Map<String, Object> document = new HashMap<>();
        
        for (String header : headers) {
            String value = record.get(header);
            
            // 尝试自动类型转换
            Object typedValue = convertValue(value, header);
            document.put(header, typedValue);
        }
        
        // 如果没有id字段，生成一个唯一ID
        if (!document.containsKey("id")) {
            document.put("id", UUID.randomUUID().toString());
        }
        
        return document;
    }
    
    /**
     * 尝试将字符串值转换为适当的类型
     */
    private Object convertValue(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        
        // 尝试数字类型
        try {
            if (value.contains(".")) {
                return Double.parseDouble(value);
            } else {
                return Long.parseLong(value);
            }
        } catch (NumberFormatException ignored) {
        }
        
        // 尝试布尔类型
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return Boolean.parseBoolean(value);
        }
        
        // 尝试日期类型（针对特定字段名）
        if (fieldName.toLowerCase().contains("date") || fieldName.toLowerCase().contains("time")) {
            try {
                Date date = dateFormat.parse(value);
                return date.getTime(); // 存储为时间戳
            } catch (ParseException ignored) {
            }
        }
        
        // 尝试数组类型（逗号分隔的值）
        if (value.contains(",") && (fieldName.toLowerCase().contains("tag") || fieldName.toLowerCase().contains("category"))) {
            return Arrays.asList(value.split(","));
        }
        
        // 默认返回字符串
        return value;
    }
    
    /**
     * 为CSV数据配置索引设置
     */
    private void configureIndexForCsv(Index index, String csvFilePath) {
        try (CSVParser parser = CSVFormat.DEFAULT.withFirstRecordAsHeader().parse(new FileReader(csvFilePath))) {
            List<String> headers = parser.getHeaderNames();
            
            Map<String, Object> settings = new HashMap<>();
            
            // 配置可搜索的属性
            List<String> searchableAttributes = new ArrayList<>(headers);
            settings.put("searchableAttributes", searchableAttributes);
            
            // 自动检测并配置可过滤的属性
            List<String> filterableAttributes = new ArrayList<>();
            for (String header : headers) {
                String lowerHeader = header.toLowerCase();
                if (lowerHeader.contains("category") || 
                    lowerHeader.contains("status") || 
                    lowerHeader.contains("type") || 
                    lowerHeader.contains("tag") || 
                    lowerHeader.contains("author") ||
                    lowerHeader.contains("year") ||
                    lowerHeader.contains("month")) {
                    filterableAttributes.add(header);
                }
            }
            settings.put("filterableAttributes", filterableAttributes);
            
            // 自动检测并配置可排序的属性
            List<String> sortableAttributes = new ArrayList<>();
            for (String header : headers) {
                String lowerHeader = header.toLowerCase();
                if (lowerHeader.contains("date") || 
                    lowerHeader.contains("time") || 
                    lowerHeader.contains("count") || 
                    lowerHeader.contains("view") ||
                    lowerHeader.contains("price") ||
                    lowerHeader.contains("rating")) {
                    sortableAttributes.add(header);
                }
            }
            settings.put("sortableAttributes", sortableAttributes);
            
            indexManager.configureIndexSettings(index, settings);
            
        } catch (IOException e) {
            logger.error("配置索引失败: {}", e.getMessage(), e);
        }
    }
    
    /**
     * 清空索引中的所有文档
     */
    public void clearIndex(String indexName) {
        try {
            Index index = indexManager.getIndex(indexName);
            index.deleteAllDocuments();
            logger.info("索引 '{}' 已清空", indexName);
        } catch (MeilisearchException e) {
            logger.error("清空索引失败: {}", e.getMessage(), e);
            throw new RuntimeException("清空索引操作失败", e);
        }
    }
}