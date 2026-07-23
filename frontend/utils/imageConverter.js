const app = getApp();

/**
 * 将图片地址转换为base64并存储到全局数据中
 * @param {string} imageUrl - 图片路径
 * @param {string} purpose - 用途
 * @param {string} isPublic - 是否公开
 * @returns {Promise} - 返回Promise以便调用者可以知道转换何时完成
 */
const conversionAddressToBase64 = (imageUrl, purpose, isPublic) => {
  return new Promise((resolve, reject) => {
    // 确保app.globalData.images是一个JavaScript对象
    if (!app.globalData.images) {
      app.globalData.images = {};
    }
    wx.getFileSystemManager().readFile({
      filePath: imageUrl,
      encoding: "base64",
      success(res) {
        const base64Image = res.data;
        const data = {
          image: base64Image,
          purpose: purpose,
          isPublic: isPublic
        };
        const key = Object.keys(app.globalData.images).length + 1;
        // 结束异步的通知
        resolve(app.globalData.images[key] = data);
      },
      fail(err) {
        console.error('读取文件失败:', err);
        reject(err);
      }
    });
  });
}

// 处理详情图片（map格式 {sortindex: {url, mediaId}}）
const handleDetailImages = (detailImages) => {
  if (!detailImages || typeof detailImages !== 'object' || detailImages === null) {
    return Promise.resolve([]);
  }
  
  console.log('详情图片为map格式:', detailImages);
  
  // 按数值键排序，提取每项的 url
  const sortedKeys = Object.keys(detailImages).sort((a, b) => Number(a) - Number(b));
  const imageUrls = sortedKeys.map(k => {
    const item = detailImages[k];
    return item && typeof item === 'object' ? item.url : '';
  }).filter(u => !!u);
  
  // 为每个详情图片创建一个Promise
  const promises = imageUrls.map((imageUrl) => {
    return conversionAddressToBase64(imageUrl);
  });
  
  // 等待所有Promise完成
  return Promise.all(promises);
};

module.exports = {
  conversionAddressToBase64,
  handleDetailImages
};