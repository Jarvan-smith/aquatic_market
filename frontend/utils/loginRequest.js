const loginRequest = function(targetRole) {
  const app = getApp();
  
  // 返回Promise确保异步操作完成后再返回结果
  return new Promise((resolve, reject) => {
    let s = 0; // s不是角色状态，只是用来判断是否要导航到注册页面的变量
    
    // 步骤1: 包装wx.login为Promise
    new Promise((loginResolve, loginReject) => {
      wx.login({
        success: (loginRes) => {
          if (!loginRes.code) {
            wx.showToast({ title: '未获取logincode', icon: 'error' });
            loginReject(new Error('未获取logincode'));
            return;
          }
          console.log('loginRes:', loginRes);
          console.log('code:', loginRes.code); // 调试用
          loginResolve(loginRes.code);
        },
        fail: (err) => {
          wx.showToast({ title: '未获取logincode', icon: 'error' });
          loginReject(err);
        }
      });
    })
    // 步骤2: 提交code到后端
    .then(code => {
      return new Promise((requestResolve, requestReject) => {
        wx.request({
          url: `${app.globalData.baseUrl}/auth/wxLogin?code=${encodeURIComponent(code)}&targetRole=${encodeURIComponent(targetRole)}`,
          method: 'POST',
          header: {'content-type': 'application/x-www-form-urlencoded'},
          success: (res) => {
            requestResolve(res.data);
          },
          fail: (err) => {
            console.log('errObject:', err);
            console.error('未认证:', err);
            wx.showToast({
              title: '未认证',
              icon: 'none'
            });
            requestReject(err);
          }
        });
      });
    })
    // 步骤3: 处理后端响应
    .then(responseData => {
      if (responseData.code === 401) {
        s = 2;
        console.log('loginrespone:', responseData);
        app.globalData.publicKey = responseData.publicKey;
        app.globalData.sessionKey = responseData.sessionKey;
        console.log('globalData:', app.globalData);
      }
      else if (responseData.code === 200) {
        const success = saveTokens(responseData);
        if (success) {
          s = 1;
          app.initStorageData();
          console.log('loginRequest:initStorageData completed');
        }
      }
      else {
        wx.showToast({ title: '非法请求', icon: 'error' });
      }
      
      console.log('s:', s);
      resolve(s); // 确保在异步操作完成后返回s值
    })
    // 错误处理
    .catch(error => {
      console.error('登录过程出错:', error);
      resolve(s); // 出错时返回默认状态0
    });
  });
}
const saveTokens = function (responseData){
  console.log('responseData:',responseData)
      // 用户数据格式
      let user = wx.getStorageSync('user');
      if (user === ''){
        console.log('sss')
        user = responseData.user
        console.log('rrr')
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
      wx.setStorageSync('mediaToken', responseData.puToken)
      console.log('user get storage:',wx.getStorageSync('user'))
      console.log('mediaToken get storage:',wx.getStorageSync('mediaToken'))
      return !!wx.getStorageSync('user');
};
module.exports = loginRequest;