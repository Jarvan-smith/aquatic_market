// 运维页面逻辑
const app = getApp();

Page({
  data: {
    // 页面数据
  },

  onLoad: function(options) {
    // 页面加载时执行
    console.log('运维页面加载');
  },

  onShow: function() {
    // 更新tabbar选中状态
      const currentPath = this.route;
      console.log('当前页面路径:', currentPath);
      
      // 获取tabBar列表
      const tabBarList = app.globalData.tabBarState.list;
      if (!tabBarList || tabBarList.length === 0) {
        console.warn('tabBar列表为空');
        return;
      }
      
      // 查找匹配的tab索引
      let selectedIndex = -1;
      for (let i = 0; i < tabBarList.length; i++) {
        const pagePath = tabBarList[i].pagePath.replace(/^\//, '');
        const isMatch = currentPath === pagePath || currentPath.includes(pagePath);
        
        if (isMatch) {
          selectedIndex = i;
          break;
        }
      }
      
      // 更新全局选中状态
      if (selectedIndex !== -1 && app.globalData.tabBarState.selected !== selectedIndex) {
        app.globalData.tabBarState.selected = selectedIndex;
        console.log('更新全局tabBar选中状态:', selectedIndex);
        
        // 如果有自定义tabBar组件实例，通知其更新状态
        if (typeof this.getTabBar === 'function' && this.getTabBar()) {
          this.getTabBar().setData({
            selected: selectedIndex
          });
        }
      }
  },

  // 商家审核
  onBusinessReview: function() {
    console.log('start navigate');
    wx.navigateTo({
      url: '/pages/operation/businessReview/index'
    });
  },

  // 商品审核功能
  onProductReview: function() {
    console.log('start navigate to product management');
    wx.navigateTo({
      url: '/pages/sell/product-management/index'
    });
    // 这里可以添加页面跳转逻辑
    // wx.navigateTo({ url: '/subpages/operation/product-review' });
  },

  // 日志查询功能
  onLogQuery: function() {
    wx.showToast({
      title: '进入日志查询',
      icon: 'none'
    });
    // 这里可以添加页面跳转逻辑
    // wx.navigateTo({ url: '/subpages/operation/log-query' });
  },

  // 订单纠纷功能
  onOrderDispute: function() {
    wx.showToast({
      title: '进入订单纠纷',
      icon: 'none'
    });
    // 这里可以添加页面跳转逻辑
    // wx.navigateTo({ url: '/subpages/operation/order-dispute' });
  },

  // 数据预警功能
  onDataAlert: function() {
    wx.showToast({
      title: '进入数据预警',
      icon: 'none'
    });
    // 这里可以添加页面跳转逻辑
    // wx.navigateTo({ url: '/subpages/operation/data-alert' });
  },

  // 图片测试功能
  onImageTest: function() {
    console.log('跳转到图片测试页面');
    wx.navigateTo({
      url: '/pages/operation/imageTest/index'
    });
  }
});