# Meilisearch Java 数据导入与搜索工具

本项目提供了一个基于Java的Meilisearch数据导入、索引配置和搜索过滤工具。

## 功能特性

- **数据导入**：从CSV文件导入数据到Meilisearch索引
- **索引配置**：自定义索引设置，包括可搜索字段、过滤字段和排序字段
- **搜索过滤**：支持带过滤条件的高级搜索功能

## 环境要求

- Java 17 或更高版本
- Maven 3.6 或更高版本
- 运行中的Meilisearch服务

## 快速开始

### 1. 安装Java和Maven（如果尚未安装）

请先安装Java 17或更高版本以及Maven。

### 2. 配置Meilisearch连接信息

编辑`src/main/java/com/searchserver/Main.java`文件，修改以下配置：

```java
private static final String MEILISEARCH_HOST = "http://localhost:7700";
private static final String MASTER_KEY = "your_master_key_here";
```

将`MASTER_KEY`替换为您的Meilisearch主密钥。

### 3. 编译项目

```bash
mvn clean package
```

### 4. 运行程序

```bash
java -jar target/meilisearch-importer-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## 使用方法

### 导入数据

示例代码：

```java
// 在Main类中调用importFromCsv方法
String csvFilePath = "sample_data.csv";
importFromCsv(client, "documents", csvFilePath);
```

### 配置索引设置

示例代码：

```java
// 配置索引的可搜索字段、过滤字段等
configureIndexSettings(index);
```

### 使用过滤条件搜索

示例代码：

```java
// 使用过滤条件搜索
String query = "示例";
String filter = "category = '技术' AND status = 'active'";
searchWithFilters(index, query, filter);
```

## 示例数据

项目包含一个`sample_data.csv`文件，您可以直接使用它来测试数据导入功能。

## 注意事项

- 确保Meilisearch服务正在运行
- 提供正确的Master Key以进行身份验证
- 根据您的数据结构调整索引设置和过滤条件

## 依赖说明

- **meilisearch-java**：Meilisearch官方Java客户端
- **jackson-databind**：JSON处理
- **commons-csv**：CSV文件解析
- **logback-classic**：日志记录

## 许可证

MIT License