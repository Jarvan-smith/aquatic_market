// 头像和昵称修改页面逻辑
const app = getApp();
const imageConverter = require('../../../utils/imageConverter');
const mediaRequest = require('../../../utils/mediaRequest');
Page({
  data: {
    nickName: '',
    avatarUrl: '',
    prToken:null,
    sessionKey: null,
    tempAvatarPath: '', // 临时保存选择的头像路径
    isModified: false, // 标记是否有修改
    avatarChanged: false // 标记是否更改了头像
  },

  onLoad: function() {
    // 从全局数据获取用户信息
    const roleData = app.globalData.roleData || {};
    this.setData({
      nickName: roleData.nickName || '',
      avatarUrl: roleData.avatarUrl || '/assets/icons/default-avatar.png'
    });
    // 使用媒体请求工具加载头像（支持带鉴权的媒体URL）
    const avatarUrl = this.data.avatarUrl;
    if (avatarUrl) {
      mediaRequest.requestMediaResource(avatarUrl)
        .then(tempFilePath => {
          this.setData({ tempAvatarPath: tempFilePath });
        })
        .catch(err => {
          console.error('edit-profile: 加载头像失败', err);
          // 失败时保持现有avatarUrl或默认图
        });
    }
  },

  // 昵称输入处理
  onNicknameInput: function(e) {
    this.setData({
      nickName: e.detail.value,
      isModified: true
    });
    console.log('nickName:',this.data.nickName)
  },

  // 头像选择处理
  onChooseAvatar: function(e) {
    // 显示的头像更新
    this.setData({
      tempAvatarPath: e.detail.avatarUrl,
      isModified: true,
      avatarChanged: true
    });
  },

  // 保存修改
  saveChanges: async function() {
    if (!this.data.isModified) {
      wx.showToast({ title: '没有修改', icon: 'none' });
      return;
    }
    wx.showLoading({ title: '保存中...', mask: true });
    console.log('nickName:',this.data.nickName);
    app.globalData.images = {};
    try {
      // 仅在头像变更时才进行图片转换
      if (this.data.avatarChanged && this.data.tempAvatarPath) {
        await imageConverter.conversionAddressToBase64(this.data.tempAvatarPath, 'AVATAR', 'true');
      }
    } catch (error) {
      console.error('图片转换失败:', error);
      wx.showToast({ title: '图片处理失败', icon: 'error' });
    }
    // 更新信息
    console.log('app.globalData.roleData.accessToken：',app.globalData.roleData.accessToken)
    console.log('app.globalData.images:',app.globalData.images)
    app.request({
      url: `${app.globalData.baseUrl}/auth/updateRole`,
      method: 'POST',
      data: {
        images: app.globalData.images,
        nickName: this.data.nickName,
        avatarChanged: this.data.avatarChanged
      }
    }).then(res => {
      // 检查https状态码
      if (res.statusCode !== 200) {
        console.error('更新失败，状态码：', res.statusCode);
        wx.showToast({ title: res.data?.message || '更新失败', icon: 'error' });
        this.setData({ loading: false });
        wx.hideLoading();
        return;
      }
      const responseData = res.data;
      const user = wx.getStorageSync('user');
      app.globalData.roleData.nickName = responseData.nickName;
      app.globalData.roleData.avatarUrl= responseData.avatarUrl;
      user[app.globalData.lastLoginRole] = app.globalData.roleData;
      wx.setStorageSync('user', user);
      console.log('storged user:',wx.getStorageSync('user'));
      wx.hideLoading();
      wx.showToast({ title: '保存成功', icon: 'success' });
      wx.navigateBack();
    }).catch(err => {
      console.error('保存失败:', err);
      wx.hideLoading();
      wx.showToast({ title: '保存失败', icon: 'error' });
    });
    wx.hideLoading();
    }
    
});