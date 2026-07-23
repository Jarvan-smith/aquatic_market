const app = getApp();
// 工具空引用，以确保通过代码质量审核
// const loginRequest = require('../../utils/loginRequest');
// const encrypt = require('../../utils/encrypt');
// const provinceAndCity = require('../../utils/provinceAndCity');
// const updateRoleStatus = require('../../utils/updateRoleStatus');

Page({
    onLoad: function() {
      // const neverLogin = !app.globalData.isLogin;
      // if(neverLogin){
      //     wx.navigateTo({
      //         url: '/subpages/auth/login/login'
      //     })
      // }
    },
        /**
     * 生命周期函数--监听页面初次渲染完成
     */ 
    onReady() {
      // const neverLogin = !app.globalData.isLogin;
      // if(neverLogin){
      //     wx.navigateTo({
      //         url: '/subpages/auth/login/login'
      //     })
      // }
    },
    /**
     * 生命周期函数--监听页面显示
     */
    onShow() {
      const neverLogin = !app.globalData.isLogin;
      if(neverLogin){
          wx.navigateTo({
              url: '/subpages/auth/login/login'
          })
      }
      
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
});