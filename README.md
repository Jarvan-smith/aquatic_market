# aquatic_market
中小规模电商平台，前端是微信小程序，个人作品展示用。

# 环境
## 业务服务端
1. java version 17.0.15
2. Apache Maven 3.9.10
3. mysql  Ver 8.0.42
4. redis
## 搜索服务端
1. java version 17.0.15
2. https://github.com/meilisearch/meilisearch/releases/tag/v1.24.0
## 媒体服务器
1. java version 17.0.15
2. 媒体数据结构：
  ```
images {
  	1:{
  		image: base64Image,
  		purpose: purpose,
      	isPublic: isPublic,
  	}
  	2:{
  		image: base64Image,
  		purpose: purpose,
      	isPublic: isPublic,
  	}
  }
  
  ```
## 前端
微信开发者工具， node.js
## 完整配置
ProjectRoot/backend/pom.xml
