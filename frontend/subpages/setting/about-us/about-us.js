// 关于我们页面逻辑
Page({
  data: {
    appInfo: {
      name: '泓汇鲜（海水淡水产品综合平台）',
      version: 'v1.0.0',
      description: '专注于水产行业的移动电商平台',
      company: '诏安县蚝门水产品有限公司',
      
    },
    socialLinks: [
      {
        name: '微信公众号',
        icon: '/assets/icons/wechat.png'
      },
      {
        name: '抖音',
        icon: '/assets/icons/douyin.png'
      },
      {
        name: '微博',
        icon: '/assets/icons/weibo.png'
      }
    ],
    copyright: '© 2026 蚝门科技有限公司 版权所有'
  },

  onLoad: function() {
    // 可以在这里加载最新的应用信息
    this.checkUpdate();
  },

  // 检查更新
  checkUpdate: function() {
    if (wx.canIUse('getUpdateManager')) {
      const updateManager = wx.getUpdateManager();
      
      updateManager.onCheckForUpdate(function(res) {
        // 有新版本时提示用户
        if (res.hasUpdate) {
          wx.showModal({
            title: '发现新版本',
            content: '有新版本可用，是否立即更新？',
            success: (modalRes) => {
              if (modalRes.confirm) {
                updateManager.onUpdateReady(function() {
                  wx.showModal({
                    title: '更新提示',
                    content: '新版本已下载完成，是否重启应用？',
                    success: (readyRes) => {
                      if (readyRes.confirm) {
                        updateManager.applyUpdate();
                      }
                    }
                  });
                });
              }
            }
          });
        }
      });
    }
  },

  // 查看官网
  viewWebsite: function() {
    wx.navigateTo({
      url: '/subpages/common/webview/webview?url=' + encodeURIComponent(this.data.appInfo.website)
    });
  },

  // 联系客服
  contactSupport: function() {
    wx.showActionSheet({
      itemList: ['拨打电话', '发送邮件'],
      success: (res) => {
        if (res.tapIndex === 0) {
          wx.makePhoneCall({
            phoneNumber: this.data.appInfo.phone
          });
        } else if (res.tapIndex === 1) {
          wx.setClipboardData({
            data: this.data.appInfo.email,
            success: () => {
              wx.showToast({ title: '邮箱已复制' });
            }
          });
        }
      }
    });
  },

  // 查看隐私政策
  viewPrivacyPolicy: function() {
    wx.navigateTo({
      url: '/subpages/common/webview/webview?url=/pages/privacy-policy.html'
    });
  },

  // 查看用户协议
  viewUserAgreement: function() {
    wx.navigateTo({
      url: '/subpages/common/webview/webview?url=/pages/user-agreement.html'
    });
  },

  // 返回上一页
  onBackTap: function() {
    wx.navigateBack();
  }
});