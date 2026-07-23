// pages/operation/imageTest/index.js
Page({
  data: {
    decodedImages: []
  },

  onLoad: function() {
    // 获取全局数据中的图片信息
    const globalImages = getApp().globalData.images || {};
    console.log('Global images data:', globalImages);
    
    // 解码图片并显示
    this.decodeAndDisplayImages(globalImages);
  },

  decodeAndDisplayImages: function(images) {
    const decodedImages = [];
    
    console.log('Images keys:', Object.keys(images));
    
    // 直接遍历所有键，不进行排序
    Object.keys(images).forEach(key => {
      const imageData = images[key];
      if (imageData && imageData.image) {
        // 处理base64编码的图片，添加必要的前缀以在小程序中正确显示
        let imageSrc = imageData.image;
        // 检查是否已经包含data:image前缀，如果没有则添加
        if (!imageSrc.startsWith('data:image')) {
          // 假设是png格式，实际使用时可能需要根据实际情况调整
          imageSrc = 'data:image/png;base64,' + imageSrc;
        }
        
        decodedImages.push({
          key: key,
          src: imageSrc
        });
      }
    });
    
    this.setData({
      decodedImages: decodedImages
    });
    
    console.log('Decoded images count:', decodedImages.length);
  },

  // 刷新图片显示
  refreshImages: function() {
    const globalImages = getApp().globalData.images || {};
    this.decodeAndDisplayImages(globalImages);
  },

  // 查看图片详情
  previewImage: function(e) {
    const index = e.currentTarget.dataset.index;
    const urls = this.data.decodedImages.map(item => item.src);
    
    wx.previewImage({
      current: urls[index],
      urls: urls
    });
  },

  // 批量通过测试商品
  batchApproveTestProducts: function() {
    const app = getApp();
    
    wx.showLoading({ title: '获取审核中商品...' });
    
    // 1. 请求审核中商品列表
    app.request({
      url: 'https://www.haomen.xin/product/listByStatus',
      method: 'GET',
      data: {
        productStatus: '审核中',
        page: 0,
        size: 60
      }
    }).then(res => {
      console.log('审核中商品列表:', res);
      
      if (res.data && res.data.code === 200 && res.data.data && res.data.data.content) {
        // 2. 构建idList
        const idList = res.data.data.content.map(item => item.id);
        
        // 3. 打印idList
        console.log('idList:', idList);
        console.log('idList长度:', idList.length);
        
        if (idList.length === 0) {
          wx.showToast({ title: '暂无审核中商品', icon: 'none' });
          return Promise.resolve();
        }
        
        wx.showLoading({ title: '开始批量审核...' });
        
        // 4. 使用Promise链顺序请求审核接口
        return idList.reduce((promise, productId, index) => {
          return promise.then(() => {
            console.log(`审核第${index + 1}个商品，ID: ${productId}`);
            
            return app.request({
              url: 'https://www.haomen.xin/product/audit',
              method: 'POST',
              data: {
                auditStatus: '通过',
                productId: productId
              }
            }).then(auditRes => {
              console.log(`审核结果 ${index + 1}:`, auditRes);
              return Promise.resolve();
            }).catch(auditErr => {
              console.error(`审核失败 ${index + 1}:`, auditErr);
              // 继续处理下一个，不中断整个流程
              return Promise.resolve();
            });
          });
        }, Promise.resolve());
      } else {
        wx.showToast({ title: '获取商品列表失败', icon: 'none' });
        return Promise.resolve();
      }
    }).then(() => {
      wx.hideLoading();
      wx.showToast({ title: '批量审核完成', icon: 'success' });
    }).catch(err => {
      console.error('批量审核失败:', err);
      wx.hideLoading();
      wx.showToast({ title: '操作失败', icon: 'error' });
    });
  }
});