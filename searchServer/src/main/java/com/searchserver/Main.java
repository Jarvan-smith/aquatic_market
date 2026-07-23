package com.searchserver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meilisearch.sdk.Index;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) {
        logger.info("Meilisearch 数据导入与索引管理工具启动");
        
        try {
            // 初始化配置
            Config config = new Config();
            
            // 创建索引管理器实例
            IndexManager indexManager = new IndexManager(config);
            
            // 创建数据导入器实例
            DataImporter dataImporter = new DataImporter(indexManager);
            
            // 处理命令行参数
            if (args.length > 0) {
                String command = args[0].toLowerCase();
                
                switch (command) {
                    case "import":
                        // 导入CSV数据
                        if (args.length > 1) {
                            String csvFilePath = args[1];
                            String indexName = args.length > 2 ? args[2] : config.getDefaultIndexName();
                            logger.info("开始导入CSV文件: {} 到索引: {}", csvFilePath, indexName);
                            dataImporter.importFromCsv(csvFilePath, indexName, 1000);
                            logger.info("文件导入完成");
                        } else {
                            showUsage();
                        }
                        break;
                    
                    case "search":
                        // 搜索文档
                        if (args.length > 1) {
                            String query = args[1];
                            String filter = args.length > 2 ? args[2] : "";
                            String indexName = args.length > 3 ? args[3] : config.getDefaultIndexName();
                            Index index = indexManager.getIndex(indexName);
                            logger.info("搜索查询: '{}' 过滤器: '{}' 索引: '{}'", query, filter, indexName);
                            
                            Map<String, Object> result = indexManager.search(index, query, filter, 20, 0);
                            logger.info("搜索结果: {}", objectMapper.writeValueAsString(result));
                            // 获取命中结果数量
                            if (result.containsKey("hits")) {
                                Object hits = result.get("hits");
                                if (hits instanceof List) {
                                    logger.info("找到 {} 条匹配结果", ((List<?>) hits).size());
                                }
                            }
                        } else {
                            showUsage();
                        }
                        break;
                    
                    case "configure":
                        // 配置索引
                        String indexName = args.length > 1 ? args[1] : config.getDefaultIndexName();
                        Index index = indexManager.getIndex(indexName);
                        Map<String, Object> settings = indexManager.createDefaultSettings();
                        indexManager.configureIndexSettings(index, settings);
                        logger.info("索引 '{}' 配置完成", indexName);
                        break;
                    
                    case "stats":
                        // 显示索引统计
                        indexName = args.length > 1 ? args[1] : config.getDefaultIndexName();
                        Map<String, Object> stats = indexManager.getIndexStats(indexName);
                        logger.info("索引 '{}' 统计信息: {}", indexName, objectMapper.writeValueAsString(stats));
                        break;
                    
                    case "clear":
                        // 清空索引
                        indexName = args.length > 1 ? args[1] : config.getDefaultIndexName();
                        dataImporter.clearIndex(indexName);
                        break;
                    
                    default:
                        // 如果没有指定命令，但提供了文件路径，则默认执行导入
                        if (args[0].endsWith(".csv")) {
                            logger.info("默认模式: 导入CSV文件: {}", args[0]);
                            dataImporter.importFromCsv(args[0]);
                        } else {
                            showUsage();
                        }
                }
            } else {
                showUsage();
                
                // 显示连接信息
                logger.info("Meilisearch服务器: {}", config.getMeilisearchHost());
                logger.info("默认索引: {}", config.getDefaultIndexName());
            }
            
        } catch (Exception e) {
            logger.error("程序执行出错", e);
            e.printStackTrace();
        }
    }
    
    /**
     * 显示使用帮助信息
     */
    private static void showUsage() {
        System.out.println("\nMeilisearch 数据导入与索引管理工具");
        System.out.println("用法:");
        System.out.println("  java -jar meilisearch-importer.jar import <CSV文件路径> [索引名称]");
        System.out.println("  java -jar meilisearch-importer.jar search <查询语句> [过滤条件] [索引名称]");
        System.out.println("  java -jar meilisearch-importer.jar configure [索引名称]");
        System.out.println("  java -jar meilisearch-importer.jar stats [索引名称]");
        System.out.println("  java -jar meilisearch-importer.jar clear [索引名称]");
        System.out.println("  java -jar meilisearch-importer.jar <CSV文件路径>   # 快捷导入模式");
        System.out.println("\n示例:");
        System.out.println("  导入CSV文件: java -jar meilisearch-importer.jar import sample_data.csv");
        System.out.println("  搜索文档:    java -jar meilisearch-importer.jar search '产品' 'category=电子产品'");
        System.out.println("  配置索引:    java -jar meilisearch-importer.jar configure");
        System.out.println("  查看统计:    java -jar meilisearch-importer.jar stats");
    }
}