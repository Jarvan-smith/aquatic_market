// 意见反馈页面逻辑
Page({
  data: {
    feedbackType: '',
    feedbackTypes: [
      { id: 'bug', name: '功能异常' },
      { id: 'suggestion', name: '功能建议' },
      { id: 'complaint', name: '投诉' },
      { id: 'other', name: '其他' }
    ],
    feedbackContent: '',
    contactInfo: '',
    images: [],
    maxImages: 4,
    isSubmitting: false
  },

  // 选择反馈类型
  selectFeedbackType: function(e) {
    const typeId = e.currentTarget.dataset.id;
    this.setData({
      feedbackType: typeId
    });
  },

  // 输入反馈内容
  inputFeedbackContent: function(e) {
    this.setData({
      feedbackContent: e.detail.value
    });
  },

  // 输入联系方式
  inputContactInfo: function(e) {
    this.setData({
      contactInfo: e.detail.value
    });
  },

  // 选择图片
  chooseImage: function() {
    if (this.data.images.length >= this.data.maxImages) {
      wx.showToast({ title: '最多上传' + this.data.maxImages + '张图片', icon: 'none' });
      return;
    }

    wx.chooseImage({
      count: this.data.maxImages - this.data.images.length,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempFilePaths = res.tempFilePaths;
        this.setData({
          images: [...this.data.images, ...tempFilePaths]
        });
      }
    });
  },

  // 删除图片
  deleteImage: function(e) {
    const index = e.currentTarget.dataset.index;
    const images = this.data.images;
    images.splice(index, 1);
    this.setData({
      images: images
    });
  },

  // 预览图片
  previewImage: function(e) {
    const index = e.currentTarget.dataset.index;
    wx.previewImage({
      current: this.data.images[index],
      urls: this.data.images
    });
  },

  // 提交反馈
  submitFeedback: function() {
    if (this.data.isSubmitting) return;

    // 验证表单
    if (!this.data.feedbackType) {
      wx.showToast({ title: '请选择反馈类型', icon: 'none' });
      return;
    }

    if (!this.data.feedbackContent.trim()) {
      wx.showToast({ title: '请输入反馈内容', icon: 'none' });
      return;
    }

    if (this.data.feedbackContent.length < 10) {
      wx.showToast({ title: '反馈内容至少10个字符', icon: 'none' });
      return;
    }

    // 开始提交
    this.setData({ isSubmitting: true });

    // 模拟上传图片和提交表单
    const uploadPromises = this.data.images.map(tempFilePath => {
      return new Promise((resolve, reject) => {
        wx.uploadFile({
          url: 'https://api.haomengmarket.com/upload', // 假设的上传接口
          filePath: tempFilePath,
          name: 'image',
          success: (res) => {
            const data = JSON.parse(res.data);
            resolve(data.url); // 假设返回的是图片URL
          },
          fail: (err) => {
            reject(err);
          }
        });
      });
    });

    Promise.all(uploadPromises)
      .then(imageUrls => {
        // 构造反馈数据
        const feedbackData = {
          type: this.data.feedbackType,
          content: this.data.feedbackContent,
          contact: this.data.contactInfo,
          images: imageUrls
        };

        // 模拟提交反馈
        setTimeout(() => {
          console.log('提交的反馈数据:', feedbackData);
          
          this.setData({ 
            isSubmitting: false,
            feedbackType: '',
            feedbackContent: '',
            contactInfo: '',
            images: []
          });
          
          wx.showToast({
            title: '反馈提交成功，感谢您的宝贵意见！',
            icon: 'success',
            duration: 2000,
            success: () => {
              setTimeout(() => {
                wx.navigateBack();
              }, 2000);
            }
          });
        }, 1000);
      })
      .catch(err => {
        console.error('提交反馈失败:', err);
        this.setData({ isSubmitting: false });
        wx.showToast({ title: '提交失败，请重试', icon: 'error' });
      });
  },

  // 返回上一页
  onBackTap: function() {
    wx.navigateBack();
  }
});