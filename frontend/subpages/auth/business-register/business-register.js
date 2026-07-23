// 商家入驻页面逻辑
const app = getApp();
const imageConverter = require('../../../utils/imageConverter');

Page({
  data: {
    // 表单数据
    shopName: '',
    licenseImage: '',
    idFrontImage: '',
    idBackImage: '',
    phoneCode: '',
    avatarUrl: '', // 商家头像
    isAgreed: false,
    canSubmit: false,
    loading: false,
    isSubmitting: false,
    // 自定义图片预览弹窗数据
    showPreviewModal: false,
    previewImageSrc: '',
    // 手机号相关数据
    useExistingPhone: true, // 是否使用现有手机号
    phoneNum: '', // 完整手机号
    // 资质文件相关数据
    hasQualificationFiles: false, // 是否添加资质文件
    qualificationImages: [], // 资质文件图片列表
    maxImagesCount: 5 // 最大图片数量
  },

  onLoad: function() {
    // 获取全局数据中的手机号
    const roleData = app.globalData.roleData || {};
    const phoneNum = roleData.phoneNum || '';
    this.setData({
      useExistingPhone: true, // 默认选中
      phoneNum: phoneNum
    });
  },

  // 返回上一页
  onBackTap: function() {
    wx.navigateBack();
  },

  // 上传营业执照
  onUploadLicense: function() {
    this.chooseImage('licenseImage');
  },

  // 上传身份证人像面
  onUploadIdFront: function() {
    this.chooseImage('idFrontImage');
  },

  // 上传身份证国徽面
  onUploadIdBack: function() {
    this.chooseImage('idBackImage');
  },



  // 头像选择处理
  onChooseAvatar: function(e) {
    // 保存选择的头像路径
    this.setData({
      avatarUrl: e.detail.avatarUrl
    });
    this.checkSubmitable();
  },
  
  // 选择图片通用方法
  chooseImage: function(imageType) {
    const that = this;
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      maxDuration: 30,
      camera: 'back',
      success: function(res) {
        const tempFilePath = res.tempFiles[0].tempFilePath;
        that.setData({
          [imageType]: tempFilePath
        });
        that.checkSubmitable();
      },
      fail: function(err) {
        console.error('选择图片失败:', err);
      }
    });
  },

  // 商家名称输入处理
  onShopNameInput: function(e) {
    this.setData({
      shopName: e.detail.value
    });
    this.checkSubmitable();
  },

  // 检查商家名称是否重名
  checkShopName: function() {
    const { shopName } = this.data;
    if (!shopName || shopName.trim() === '') {
      wx.showToast({ title: '请输入商家名称', icon: 'error' });
      return;
    };
    
    wx.showLoading({ title: '检查中...' });
    // 调用服务端API检查名称是否已存在
    app.request({
      url: `${app.globalData.baseUrl}/role/checkName`,
      method: 'POST',
      data: {
        nickName: shopName.trim()
      }
    }).then(res => {
      console.log('res:',res);
      wx.hideLoading();
      
      if (res.statusCode === 200 && res.data) {
        const { isExists } = res.data;
        if (isExists === true) {
          wx.showToast({ title: '名称已存在', icon: 'none' });
        } else if (isExists === false) {
          wx.showToast({ title: '名称未被使用', icon: 'success' });
        } else {
          wx.showToast({ title: '检查失败，请重试', icon: 'error' });
        }
      } else {
        wx.showToast({ title: '服务器响应异常', icon: 'error' });
        console.error('检查重名失败:', res);
      }
    }).catch(err => {
      wx.hideLoading();
      wx.showToast({ title: '网络异常，请重试', icon: 'error' });
      console.error('检查重名网络失败:', err);
    });
  },

  // 切换协议同意状态
  toggleAgreement: function() {
    this.setData({
      isAgreed: !this.data.isAgreed
    });
    this.checkSubmitable();
  },

  // 检查是否可以提交
  checkSubmitable: function() {
    const { shopName, licenseImage, idFrontImage, idBackImage, isAgreed, useExistingPhone, phoneCode, avatarUrl } = this.data;
    // 如果不使用现有手机号，则必须有phoneCode
    const phoneValid = useExistingPhone || !!phoneCode;
    
    const canSubmit = shopName.trim() !== '' && 
                      !!licenseImage && 
                      !!idFrontImage && 
                      !!idBackImage && 
                      !!avatarUrl &&
                      isAgreed &&
                      phoneValid;
    
    this.setData({ canSubmit });
    console.log('this.data:',this.data)
  },
  
  // 切换是否使用现有手机号
  toggleUseExistingPhone: function() {
    this.setData({
      useExistingPhone: !this.data.useExistingPhone
    });
    this.checkSubmitable();
  },
  
  // 手机号实时验证处理
  onGetPhoneNumber: function(e) {
    if (e.detail.errMsg === 'getRealtimePhoneNumber:ok') {
      this.setData({
        phoneCode: e.detail.code
      });
      this.checkSubmitable();
    } else {
      console.log('获取手机号失败:', e);
      wx.showToast({ title: '请授权手机号', icon: 'error' });
    }
  },
  
  // 切换资质文件复选框状态
  toggleQualificationCheckbox: function() {
    const hasQualificationFiles = !this.data.hasQualificationFiles;
    
    this.setData({
      hasQualificationFiles: hasQualificationFiles
    });
    
    // 如果取消勾选，清空已选图片
    if (!hasQualificationFiles) {
      this.setData({
        qualificationImages: []
      });
    }
  },
  
  // 选择资质文件图片
  chooseQualificationImage: function() {
    const that = this;
    const remainingSlots = this.data.maxImagesCount - this.data.qualificationImages.length;
    
    // 检查是否已达到最大图片数量
    if (remainingSlots <= 0) {
      wx.showToast({
        title: `最多只能上传${this.data.maxImagesCount}张图片`,
        icon: 'none'
      });
      return;
    }
    
    wx.chooseMedia({
      count: 1, // 每次只能选择1张图片
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      maxDuration: 30,
      camera: 'back',
      success: function(res) {
        // 处理选中的图片
        const newImage = res.tempFiles[0].tempFilePath; // 只取第一张图片
        const updatedImages = [...that.data.qualificationImages, newImage];
        
        // 更新图片列表
        that.setData({
          qualificationImages: updatedImages
        });
        
        console.log('添加资质文件成功，当前qualificationImages数组:', that.data.qualificationImages);
      },
      fail: function(err) {
        console.error('选择资质文件图片失败:', err);
      }
    });
  },
  
  // 删除资质文件图片
  deleteQualificationImage: function(e) {
    const index = e.currentTarget.dataset.index;
    const qualificationImages = [...this.data.qualificationImages];
    
    // 删除图片
    qualificationImages.splice(index, 1);
    
    // 更新图片列表
    this.setData({
      qualificationImages: qualificationImages
    });
    
    console.log('删除资质文件成功，当前qualificationImages数组:', this.data.qualificationImages);
  },

  // 显示营业执照示例
  showLicenseExample: function() {
    // 使用自定义预览弹窗显示图片
    this.setData({
      previewImageSrc: '/assets/icons/license-example.jpg',
      showPreviewModal: true
    });
  },

  // 显示身份证示例
  showIdCardExample: function() {
    // 使用自定义预览弹窗显示图片
    this.setData({
      previewImageSrc: '/assets/icons/default-avatar.png',
      showPreviewModal: true
    });
  },
  // 关闭图片预览弹窗
  closePreviewModal: function() {
    this.setData({ showPreviewModal: false });
  },
  stopPropagation: function() {
    // 空函数，用于阻止点击预览内容时触发外层的关闭事件
  },

  // 提交审核
  onSubmit: function() {
    if (!this.data.canSubmit || this.data.loading) return;
    this.setData({ loading: true, isSubmitting: true });
    wx.showLoading({ title: '提交中...', mask: true });
    
    const that = this;
    app.globalData.images = {};
    
    imageConverter.conversionAddressToBase64(this.data.avatarUrl, 'AVATAR', 'true')
      .then(function() {
        return imageConverter.conversionAddressToBase64(that.data.licenseImage, 'BUSINESSLICENSE', 'false');
      })
      .then(function() {
        return imageConverter.conversionAddressToBase64(that.data.idFrontImage, 'IDFRONT', 'false');
      })
      .then(function() {
        return imageConverter.conversionAddressToBase64(that.data.idBackImage, 'IDBACK', 'false');
      })
      .then(function() {
        // 处理多张资质图片，添加每张图片处理后50毫秒的延迟
        if (that.data.qualificationImages && that.data.qualificationImages.length > 0) {
          // 创建延迟函数
          const delay = ms => new Promise(resolve => setTimeout(resolve, ms));
          
          // 按顺序处理图片并添加延迟
          return that.data.qualificationImages.reduce(async (prevPromise, element) => {
            await prevPromise;
            await imageConverter.conversionAddressToBase64(element, 'ROLEQUALIFICATION', 'false');
            return delay(50); // 处理完一张图片后延迟50毫秒
          }, Promise.resolve());
        }
        return Promise.resolve();
      })
      .then(function() {
        console.log('app.globalData.images:',app.globalData.images);
        // 提交到后端
          return app.request({
            url: app.globalData.baseUrl + '/auth/businessRegister',
            method: 'POST',
            data: {
              images: app.globalData.images,
              phoneCode: that.data.phoneCode,
              nickName: that.data.shopName,
              additional: that.data.additional
            }
          });
      })
      .then(function(uploadRes) {
        try {
          // 检查https状态码
          if (uploadRes.statusCode !== 200) {
            console.error('注册失败，状态码：', uploadRes.statusCode);
            console.error('完整响应数据：', uploadRes.data);
            // 同时检查error和message字段，优先使用存在的错误信息
            const errorMsg = uploadRes.data?.error || uploadRes.data?.message || '注册失败，请稍后重试';
            wx.showModal({
              title: '提交失败',
              content: errorMsg,
              showCancel: false,
              confirmText: '确定'
            });
            that.setData({ loading: false });
            wx.hideLoading();
            return;
          }
          
          const responseData = uploadRes.data;
          that.saveTokens(responseData);
          // app.globalData.isLogin = true;
          app.initStorageData();
          that.setData({ loading: false });
          wx.hideLoading();
          
          // 显示服务端返回的成功信息
          wx.showModal({
            title: '提交成功',
            content: responseData.message || '您的入驻申请已提交成功，我们将尽快审核',
            showCancel: false,
            confirmText: '确定',
            success: function() {
              // 点击确定后跳转首页
              wx.switchTab({url: '/pages/index/index'});
            }
          });
        } catch (e) {
          console.error('error:', e);
          wx.showModal({
            title: '提交失败',
            content: '服务器响应格式错误，请稍后重试',
            showCancel: false,
            confirmText: '确定'
          });
          that.setData({ loading: false });
          wx.hideLoading();
        }
      })
      .catch(function(e) {
        console.log('failed:', e);
        // 获取详细的错误信息
        let errorMsg = '注册失败，请稍后重试';
        if (e.data && e.data.message) {
          errorMsg = e.data.message;
        } else if (e.errMsg) {
          errorMsg = e.errMsg;
        }
        
        wx.showModal({
          title: '提交失败',
          content: errorMsg,
          showCancel: false,
          confirmText: '确定',
          success: function() {
            // 点击确定后跳转首页
            wx.navigateTo({url: '../../../pages/index/index'});
          }
        });
        that.setData({ loading: false });
        wx.hideLoading();
      });
  },
  saveTokens(responseData) {
    console.log('responseData:',responseData)
   // 用户数据格式
   let user = wx.getStorageSync('user');
   if (user === ''){
     user = responseData.user
   }
   const lastLoginRole = responseData.role;
   const Data = {
     accessToken: responseData.accessToken,
     refreshToken: responseData.refreshToken,
     roleType: responseData.roleType,
     avatarUrl: responseData.avatarUrl,
     phoneNum: responseData.phoneNum,
     nickName: responseData.nickName,
     status: responseData.status
   };
   user[lastLoginRole] = Data;
   // 存储
   wx.setStorageSync('lastLoginRole', lastLoginRole)
   wx.setStorageSync('user', user);
   console.log('user get storage:',wx.getStorageSync('user'))
   return !!wx.getStorageSync('user');
 },
});