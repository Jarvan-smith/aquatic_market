const app = getApp();
// 设置页面逻辑
Page({
  data: {
    messageSettings: {
      receiveOrderMsg: true,
      receivePromoMsg: true,
      receiveSystemMsg: true
    }
  },

  onLoad: function() {
    this.getSettings();
  },
  onShow() {

  },

  getSettings: function() {
    try {
      const settings = wx.getStorageSync('appSettings');
      if (settings) {
        this.setData({
          messageSettings: JSON.parse(settings).messageSettings || this.data.messageSettings
        });
      }
     
    } catch (e) {
      console.error('获取设置失败:', e);
    }
  },

  // 消息接收设置点击事件
  onMessageSettingsTap: function() {
    wx.navigateTo({
      url: '/subpages/setting/message-settings/message-settings'
    });
  },

  // 切换角色点击事件
  onSwitchRoleTap: function() {
    wx.navigateTo({
      url: '/subpages/setting/switch-role/switch-role'
    });
  },

  // 关于我们点击事件
  onAboutUsTap: function() {
    wx.navigateTo({
      url: '/subpages/setting/about-us/about-us'
    });
  },

  // 帮助中心点击事件
  onHelpCenterTap: function() {
    wx.navigateTo({
      url: '/subpages/setting/help-center/help-center'
    });
  },

  // 隐私政策点击事件
  onPrivacyPolicyTap: function() {
    wx.navigateTo({
      url: '/subpages/common/webview/webview?url=/pages/privacy-policy.html'
    });
  },

  // 用户协议点击事件
  onUserAgreementTap: function() {
    wx.navigateTo({
      url: '/subpages/common/webview/webview?url=/pages/user-agreement.html'
    });
  },

  // 清除缓存点击事件
  onClearCacheTap: function() {
    wx.showModal({
      title: '提示',
      content: '确定要清除所有缓存吗？',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '清除中...' });
          try {
            // 清除除用户登录信息外的缓存
            // 获取最后登录的角色
            const lastLoginRole = wx.getStorageSync('lastLoginRole') || '顾客';
            // 使用角色名作为键获取对应的角色数据
            const roleData = wx.getStorageSync(lastLoginRole);
            const accessToken = wx.getStorageSync('accessToken');
            const role = wx.getStorageSync('role');
            
            wx.clearStorageSync();
            
            if (lastLoginRole) wx.setStorageSync('lastLoginRole', lastLoginRole);
            if (roleData) wx.setStorageSync(lastLoginRole, roleData);
            if (accessToken) wx.setStorageSync('accessToken', accessToken);
            if (role) wx.setStorageSync('role', role);
            
            wx.hideLoading();
            wx.showToast({ title: '清除成功' });
          } catch (e) {
            wx.hideLoading();
            wx.showToast({ title: '清除失败', icon: 'error' });
          }
        }
      }
    });
  },

  // 退出登录点击事件
  onLogoutTap: function() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出登录吗？',
      success: (res) => {
        if (res.confirm) {
          try {
            // 清除用户相关缓存
            wx.removeStorageSync('roleData');
            wx.removeStorageSync('accessToken');
            wx.removeStorageSync('refreshToken');
            
            // 跳转到登录页面
            wx.redirectTo({
              url: '/subpages/auth/login/login'
            });
          } catch (e) {
            console.error('退出登录失败:', e);
            wx.showToast({ title: '退出失败', icon: 'error' });
          }
        }
      }
    });
  }
});