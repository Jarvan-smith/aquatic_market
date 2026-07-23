Page({
    /**
     * 页面的初始数据
     */
    data: {
    },

    /**
     * 微信登录按钮点击事件
     */
    handleLogin() {
        if (this.data.loading) return;
        this.setData({ loading: true });
        const loginRequest = require('../../../utils/loginRequest');
        const app = getApp();
        
        // 由于loginRequest返回Promise，需要使用then方法处理异步返回值
        loginRequest(app.globalData.lastLoginRole).then(success => {
          console.log('success:', success);
          console.log('app.globalData.isLogin before:', app.globalData.isLogin);
          
          if(success === 1 ) {
            // 登录成功后设置全局登录状态
            app.globalData.isLogin = true;
            console.log('app.globalData.isLogin after:', app.globalData.isLogin);
            console.log('app.globalData.roleType:', app.globalData.roleType);
            console.log('准备跳转到首页');
            wx.switchTab({
              url: '/pages/index/index',
              success: () => {
                console.log('switchTab成功跳转到首页');
              },
              fail: (secondErr) => {
                console.error('switchTab也失败:', secondErr);
              }
            });
           
          } else if (success === 2) {
            wx.navigateTo({
              url: '/subpages/auth/register/register',
              success: () => {
                console.log('成功跳转到注册页');
              },
              fail: (err) => {
                console.error('跳转注册页失败:', err);
              }
            });
          }else{
            wx.showToast({ title: '无法连接服务端', icon: 'error' });
          }
          
          // 在Promise完成后设置loading为false
          this.setData({ loading: false });
        }).catch(err => {
          console.error('登录失败:', err);
          this.setData({ loading: false });
        });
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
            title: '登录',
            path: '/subpages/auth/login/login'
        };
    }
})