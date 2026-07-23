/**
 * 媒体资源请求工具
 * 用于请求媒体服务器的资源并返回临时文件路径
 */

/**
 * 请求媒体资源并返回临时文件路径
 * @param {String} mediaUrl - 媒体资源URL
 * @returns {Promise<String>} - 返回临时文件路径的Promise
 */
const requestMediaResource = function(mediaUrl) {
  return new Promise((resolve, reject) => {
    // 检查URL是否为空
    if (!mediaUrl || typeof mediaUrl !== 'string') {
      console.error('mediaRequest: 无效的媒体URL');
      reject(new Error('无效的媒体URL'));
      return;
    }

    // 获取全局数据
    const app = getApp();
    const globalMediaUrl = app.globalData.mediaUrl;
    const mediaToken = app.globalData.mediaToken;
    // 确保tempMedia对象存在
    if (!app.globalData.tempMedia) {
      app.globalData.tempMedia = {};
    }
    const tempMedia = app.globalData.tempMedia;
    
    // 检查是否已在缓存中
    if (tempMedia[mediaUrl]) {
      console.log('mediaRequest: 从缓存获取媒体资源');
      resolve(tempMedia[mediaUrl]);
      return;
    }

    // 判断是否是媒体服务器的资源
    const isMediaServerResource = mediaUrl.startsWith(globalMediaUrl) || 
                                (globalMediaUrl && mediaUrl.includes(globalMediaUrl));

    // 本地资源直接返回原始路径
    if (!isMediaServerResource && mediaUrl.startsWith('/')) {
      // 本地资源也加入缓存
      tempMedia[mediaUrl] = mediaUrl;
      resolve(mediaUrl);
      return;
    }

    // 媒体服务器资源，使用wx.downloadFile请求并添加Authorization头
    wx.downloadFile({
      url: mediaUrl,
      header: {
        'Authorization': `Bearer ${mediaToken}`
      },
      success: (res) => {
        if (res.statusCode === 200 && res.tempFilePath) {
          // 下载成功，将结果缓存并返回临时文件路径
          tempMedia[mediaUrl] = res.tempFilePath;
          // 记录临时文件以便退出时统一清理
          if (!app.globalData.tempFiles) {
            app.globalData.tempFiles = [];
          }
          if (app.globalData.tempFiles.indexOf(res.tempFilePath) === -1) {
            app.globalData.tempFiles.push(res.tempFilePath);
          }
          resolve(res.tempFilePath);
        } else {
          // 下载失败
          console.error('mediaRequest: 下载失败，状态码:', res.statusCode);
          reject(new Error(`下载媒体资源失败，状态码: ${res.statusCode}`));
        }
      },
      fail: (err) => {
        // 网络错误
        console.error('mediaRequest: 网络错误:', err);
        reject(new Error('网络请求失败'));
      }
    });
  });
};

/**
 * 同步请求单个媒体资源（使用Promise模拟同步行为）
 * @param {String} mediaUrl - 媒体资源URL
 * @returns {String|null} - 返回临时文件路径，失败返回null
 */
const requestMediaResourceSync = function(mediaUrl) {
  // 检查URL是否为空
  if (!mediaUrl || typeof mediaUrl !== 'string') {
    console.error('mediaRequestSync: 无效的媒体URL');
    return null;
  }

  // 获取全局数据
  const app = getApp();
  const globalMediaUrl = app.globalData.mediaUrl;
  const mediaToken = app.globalData.mediaToken;
  // 确保tempMedia对象存在
  if (!app.globalData.tempMedia) {
    app.globalData.tempMedia = {};
  }
  const tempMedia = app.globalData.tempMedia;
  
  // 检查是否已在缓存中
  if (tempMedia[mediaUrl]) {
    console.log('mediaRequestSync: 从缓存获取媒体资源');
    return tempMedia[mediaUrl];
  }

  // 判断是否是媒体服务器的资源
  const isMediaServerResource = mediaUrl.startsWith(globalMediaUrl) || 
                                (globalMediaUrl && mediaUrl.includes(globalMediaUrl));

  // 本地资源直接返回原始路径
  if (!isMediaServerResource && mediaUrl.startsWith('/')) {
    // 本地资源也加入缓存
    tempMedia[mediaUrl] = mediaUrl;
    return mediaUrl;
  }

  // 注意：微信小程序不支持真正的同步网络请求
  // 这里我们仍然使用异步API，但为了模拟同步行为，返回一个特殊标记
  // 调用方需要使用专门的串行处理方法来确保同步执行
  return '__NEED_ASYNC_PROCESS__';
};

/**
 * 串行同步处理媒体资源数组
 * @param {Array<String>} mediaUrls - 媒体资源URL数组
 * @param {Function} callback - 处理完成后的回调函数
 * @param {Object} options - 配置选项
 */
const processMediaResourcesSync = function(mediaUrls, callback, options = {}) {
  if (!Array.isArray(mediaUrls)) {
    if (typeof callback === 'function') {
      callback([]);
    }
    return;
  }

  const results = [];
  let currentIndex = 0;
  const maxRetries = options.maxRetries || 0;
  
  // 递归处理下一个URL
  function processNext() {
    if (currentIndex >= mediaUrls.length) {
      // 所有URL处理完成
      if (typeof callback === 'function') {
        callback(results);
      }
      return;
    }

    const url = mediaUrls[currentIndex];
    currentIndex++;
    
    // 使用Promise方式请求，但串行执行
    requestMediaResource(url)
      .then(tempFilePath => {
        results.push({
          originalUrl: url,
          tempFilePath: tempFilePath,
          success: true
        });
        processNext(); // 继续处理下一个
      })
      .catch(error => {
        console.error(`处理URL失败: ${url}`, error);
        results.push({
          originalUrl: url,
          tempFilePath: null,
          success: false,
          error: error.message
        });
        processNext(); // 即使失败也继续处理下一个
      });
  }

  // 开始处理
    processNext();
  };

/**
 * 批量请求媒体资源
 * @param {Array<String>} mediaUrls - 媒体资源URL数组
 * @returns {Promise<Array<Object>>} - 返回包含原始URL和临时路径的对象数组
 */
const requestMediaResources = function(mediaUrls) {
  if (!Array.isArray(mediaUrls)) {
    return Promise.reject(new Error('mediaUrls必须是数组'));
  }

  // 并行请求所有媒体资源
  const promises = mediaUrls.map(url => {
    return requestMediaResource(url)
      .then(tempFilePath => ({
        originalUrl: url,
        tempFilePath
      }))
      .catch(error => ({
        originalUrl: url,
        error: error.message,
        tempFilePath: null
      }));
  });

  return Promise.all(promises);
};

/**
 * 检查媒体URL是否需要授权
 * @param {String} url - 要检查的URL
 * @returns {Boolean} - 是否需要授权
 */
const needAuthorization = function(url) {
  const app = getApp();
  const mediaUrl = app.globalData.mediaUrl;
  return mediaUrl && url && url.includes(mediaUrl);
};

// 使用CommonJS导出方式
exports.requestMediaResource = requestMediaResource;
exports.requestMediaResourceSync = requestMediaResourceSync;
exports.processMediaResourcesSync = processMediaResourcesSync;
exports.requestMediaResources = requestMediaResources;
exports.needAuthorization = needAuthorization;
exports.default = {
  requestMediaResource,
  requestMediaResourceSync,
  processMediaResourcesSync,
  requestMediaResources,
  needAuthorization
};