const updateRoleStatus = function(lastLoginRole) {
  const app = getApp();
  const user = wx.getStorageSync('user');
  if (user === ''){
    console.log('nerver login');
    wx.navigateTo({
      url: '../subpages/auth/login',
    });
    return;
  }
  const roleData = user[lastLoginRole];
  if (!roleData) {
    console.log('role data not found');
    return;
  }

  app.request({
    url: `${app.globalData.baseUrl}/auth/getRoleStatus`,
    method: 'POST',
    data: {}
  }).then(res => {
    console.log('res.data:', res.data);
    if (res.data && res.data.status !== undefined) {
      const status = res.data.status;
      roleData.status = status;
      user[lastLoginRole] = roleData;
      wx.setStorageSync('lastLoginRole', lastLoginRole);
      wx.setStorageSync('user', user);
      app.initStorageData();
    }
  }).catch(err => {
    console.log('get status failed, message:', err);
  });
};

module.exports = updateRoleStatus;