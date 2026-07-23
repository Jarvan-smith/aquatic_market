// 消息设置页面逻辑
Page({
  data: {
    messageSettings: {
      receiveOrderMsg: true,
      receivePromoMsg: true,
      receiveSystemMsg: true
    },
    isSaving: false
  },

  onLoad: function() {
    this.loadSettings();
  },

  loadSettings: function() {
    try {
      const settings = wx.getStorageSync('appSettings');
      if (settings) {
        this.setData({
          messageSettings: JSON.parse(settings).messageSettings || this.data.messageSettings
        });
      }
    } catch (e) {
      console.error('加载消息设置失败:', e);
    }
  },

  // 订单通知开关切换
  onOrderMsgSwitchChange: function(e) {
    const receiveOrderMsg = e.detail.value;
    this.setData({
      'messageSettings.receiveOrderMsg': receiveOrderMsg
    });
    this.saveSettings();
  },

  // 促销消息开关切换
  onPromoMsgSwitchChange: function(e) {
    const receivePromoMsg = e.detail.value;
    this.setData({
      'messageSettings.receivePromoMsg': receivePromoMsg
    });
    this.saveSettings();
  },

  // 系统消息开关切换
  onSystemMsgSwitchChange: function(e) {
    const receiveSystemMsg = e.detail.value;
    this.setData({
      'messageSettings.receiveSystemMsg': receiveSystemMsg
    });
    this.saveSettings();
  },

  // 保存设置
  saveSettings: function() {
    if (this.data.isSaving) return;
    
    this.setData({ isSaving: true });
    
    try {
      // 保存到本地缓存
      let settings = wx.getStorageSync('appSettings') || '{"messageSettings":{}}';
      settings = JSON.parse(settings);
      settings.messageSettings = this.data.messageSettings;
      
      wx.setStorageSync('appSettings', JSON.stringify(settings));
      
      // 模拟向服务器同步设置
      setTimeout(() => {
        this.setData({ isSaving: false });
        wx.showToast({ title: '设置已保存' });
      }, 500);
    } catch (e) {
      console.error('保存消息设置失败:', e);
      this.setData({ isSaving: false });
      wx.showToast({ title: '保存失败', icon: 'error' });
    }
  },

  // 返回上一页
  onBackTap: function() {
    wx.navigateBack();
  }
});