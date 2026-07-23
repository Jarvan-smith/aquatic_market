// pages/sell/sell.js
const app = getApp();

Page({

    /**
     * 页面的初始数据
     */
    data: {
      
    },

    /**
     * 生命周期函数--监听页面加载
     */
    onLoad(options) {
      
    },

    /**
     * 生命周期函数--监听页面初次渲染完成
     */
    onReady() {
      
    },

    /**
     * 生命周期函数--监听页面显示
     */
    onShow() {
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

    /**
     * 生命周期函数--监听页面隐藏
     */
    onHide() {
      
    },

    /**
     * 生命周期函数--监听页面卸载
     */
    onUnload() {
      
    },

    /**
     * 页面相关事件处理函数--监听用户下拉动作
     */
    onPullDownRefresh() {
      wx.stopPullDownRefresh();
    },

    /**
     * 页面上拉触底事件的处理函数
     */
    onReachBottom() {
      
    },

    /**
     * 用户点击右上角分享
     */
    onShareAppMessage() {
      return {
        title: '商家管理中心',
        path: '/pages/sell/sell'
      };
    },

    /**
     * 返回按钮点击事件
     */
    onBackPress() {
      wx.navigateBack();
    },

    /**
     * 导航到订单管理页面
     */
    navigateToOrderManagement() {
      wx.navigateTo({
        url: '/pages/order/management/index'
      });
    },

    /**
     * 导航到打单发货页面
     */
    navigateToOrderDelivery() {
      wx.navigateTo({
        url: '/pages/order/delivery/index'
      });
    },

    /**
     * 导航到地址库管理页面
     */
    navigateToAddressManagement() {
      wx.navigateTo({
        url: '/subpages/addressList/addressList'
      });
    },

    /**
     * 导航到包裹中心页面
     */
    navigateToPackageCenter() {
      wx.navigateTo({
        url: '/pages/package/center/index'
      });
    },

    /**
     * 导航到售后管理页面
     */
    navigateToAfterSaleManagement() {
      wx.navigateTo({
        url: '/pages/aftersale/management/index'
      });
    },

    /**
     * 导航到商品管理页面
     */
    navigateToProductManagement() {
      wx.navigateTo({
        url: '/pages/sell/product-management/index'
      });
    },

    /**
     * 导航到评价管理页面
     */
    navigateToReviewManagement() {
      wx.navigateTo({
        url: '/pages/review/management/index'
      });
    },

    /**
     * 导航到店铺管理页面
     */
    navigateToStoreManagement() {
      const app = getApp();
      const roleData = app.globalData.roleData || {};
      const roleStatus = roleData.status || '';
      // 检查角色状态是否为"审核中"
      if (roleStatus === '审核中') {
        wx.showToast({
          title: '资料审核中，无法查看',
          icon: 'none'
        });
      } else {
        // 获取商家ID
        const merchantId = roleData.id || '';
        wx.navigateTo({
          url: `/subpages/auth/business-detail/index?id=${merchantId}`
        });
      }
    },

    /**
     * 导航到店铺运营页面
     */
    navigateToStoreOperation() {
      wx.navigateTo({
        url: '/pages/store/operation/index'
      });
    },
  })