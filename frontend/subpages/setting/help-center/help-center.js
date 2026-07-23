// 帮助中心页面逻辑
Page({
  data: {
    faqList: [
      {
        id: 1,
        question: '如何注册成为卖家？',
        answer: '在"我的"页面点击"切换角色"，选择"卖家"角色，然后按照提示完成实名认证和商家信息填写即可。'
      },
      {
        id: 2,
        question: '如何发布商品？',
        answer: '切换到卖家角色后，在首页点击"发布商品"按钮，填写商品信息、上传商品图片，设置价格和库存，最后点击"发布"即可。'
      },
      {
        id: 3,
        question: '如何查看订单状态？',
        answer: '在"我的"页面点击"我的订单"，可以查看所有订单及其状态。买家可以查看购买记录，卖家可以查看销售记录。'
      },
      {
        id: 4,
        question: '如何申请退款？',
        answer: '在订单详情页面，点击"申请退款"按钮，选择退款原因并填写说明，上传相关凭证，提交申请后等待卖家处理。'
      },
      {
        id: 5,
        question: '如何修改个人信息？',
        answer: '在"我的"页面点击头像或个人信息区域，进入个人资料页面，即可修改昵称、头像、联系方式等信息。'
      }
    ],
    selectedFaqId: null,
    isContacting: false
  },

  onLoad: function() {
    // 可以在这里加载最新的FAQ列表
  },

  // 切换FAQ展开/收起状态
  toggleFaq: function(e) {
    const id = e.currentTarget.dataset.id;
    this.setData({
      selectedFaqId: this.data.selectedFaqId === id ? null : id
    });
  },

  // 联系在线客服
  contactOnlineService: function() {
    wx.navigateTo({
      url: '/subpages/common/webview/webview?url=https://www.haomengmarket.com/service/chat'
    });
  },

  // 拨打电话客服
  callService: function() {
    wx.makePhoneCall({
      phoneNumber: '400-123-4567'
    });
  },

  // 意见反馈
  feedback: function() {
    wx.navigateTo({
      url: '/subpages/setting/help-center/feedback/feedback'
    });
  },

  // 搜索帮助内容
  searchHelp: function(e) {
    const keyword = e.detail.value;
    if (keyword.trim()) {
      // 这里可以实现搜索逻辑，过滤FAQ列表或请求服务器搜索
      wx.showToast({
        title: '搜索功能开发中',
        icon: 'none'
      });
    }
  },

  // 返回上一页
  onBackTap: function() {
    wx.navigateBack();
  }
});