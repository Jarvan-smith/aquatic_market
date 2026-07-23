package com.searchserver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class Config {
    private static final Logger logger = LoggerFactory.getLogger(Config.class);
    
    @Value("${meilisearch.host}")
    private String meilisearchHost;
    
    @Value("${meilisearch.masterKey:}")
    private String masterKey;
    
    @Value("${meilisearch.defaultIndex:documents}")
    private String defaultIndexName;
    
    @Value("${data.import.batchSize:1000}")
    private int batchSize;
    
    @Value("${data.import.skipEmptyValues:true}")
    private boolean skipEmptyValues;
    
    public Config() {
        logger.info("Config 初始化");
    }
    
    public String getMeilisearchHost() {
        return meilisearchHost;
    }
    
    public void setMeilisearchHost(String meilisearchHost) {
        this.meilisearchHost = meilisearchHost;
    }
    
    public String getMasterKey() {
        return masterKey;
    }
    
    public void setMasterKey(String masterKey) {
        this.masterKey = masterKey;
    }
    
    public String getDefaultIndexName() {
        return defaultIndexName;
    }
    
    public void setDefaultIndexName(String defaultIndexName) {
        this.defaultIndexName = defaultIndexName;
    }
}