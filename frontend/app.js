App({
  // 全局数据
  globalData: {
    lastLoginRole:null,
    roleData: null,
    roleType:'',
    sessionKey: null,
    publicKey: null,
    systemInfo: null,
    isLogin: false,
    mediaToken: null,
    tempMedia:{},
    baseUrl: 'https://www.haomen.xin',
    mediaUrl: 'https://www.haomen.xin:80',
    images: null,
    tabBarState: {
      selected: 0,
      list: []
    },
    hardwareId: null,
    tempFiles: []
  },
  
  // 角色变化监听器数组
  roleChangeListeners: [],
  
  // 注册角色变化监听器
  onRoleChange(callback) {
    this.roleChangeListeners.push(callback);
    // 返回移除监听器的函数
    return () => {
      const index = this.roleChangeListeners.indexOf(callback);
      if (index > -1) {
        this.roleChangeListeners.splice(index, 1);
      }
    };
  },
  
  // 触发角色变化事件
  triggerRoleChange() {
    this.roleChangeListeners.forEach(callback => {
      try {
        callback();
      } catch (error) {
        console.error('角色变化监听器执行错误:', error);
      }
    });
  },

  onLaunch() {
    this.initStorageData();
    this.ensureHardwareId();
  },

  // 进入后台不清理临时文件，交由页面 onUnload 处理
  onHide() {
    // no-op: cleanup moved to page-level onUnload
  },

  ensureHardwareId() {
    let id = this.globalData.hardwareId || wx.getStorageSync('hardwareId');
    if (!id) {
      id = this.genHardwareId();
      wx.setStorageSync('hardwareId', id);
    }
    this.globalData.hardwareId = id;
  },

  genHardwareId() {
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
      const r = Math.random() * 16 | 0, v = c === 'x' ? r : (r & 0x3 | 0x8);
      return v.toString(16);
    });
  },

  /**
   * 刷新令牌并重试请求
   */
  refreshTokenAndRetry(originalOptions, resolve, reject) {
    const lastLoginRole = this.globalData.lastLoginRole;
    const refreshToken = this.globalData.roleData.refreshToken;
    const user = wx.getStorageSync('user');
    console.log('user:',user);
    if (!refreshToken) {
      // 确保显示未登录提示
      wx.showToast({ title: '未登录', icon: 'none' });
      // 短暂延迟后再跳转，让用户有时间看到提示
      setTimeout(() => {
        wx.navigateTo({ url: '/subpages/auth/login/login' });
      }, 1500);
      reject(new Error('刷新令牌不存在'));
      return;
    }

    // 请求刷新令牌
    wx.request({
      url: `${this.globalData.baseUrl}/auth/refresh-token`,
      method: 'POST',
      data: {token: refreshToken },
      success: (res) => {
        if (res.statusCode === 200 && res.data.accessToken) {
          // 更新当前角色的令牌信息
          this.globalData.roleData.accessToken = res.data.accessToken;
          this.globalData.roleData.refreshToken = res.data.refreshToken;
          
          // 更新storage数据和全局数据
          user[lastLoginRole] = this.globalData.roleData;
          // 保存到本地存储
          wx.setStorageSync('user', user);
          console.log('令牌刷新成功，当前角色:', lastLoginRole);
          // 重试原始请求
          this.request(originalOptions).then(resolve).catch(reject);
          console.log('已重试原始请求')
        } else {
          // 刷新令牌失败，需要重新登录
          wx.navigateTo({ url: '/subpages/auth/login/login' });
          reject(new Error('刷新令牌失败'));
        }
      },
      fail: () => {
        wx.showToast({ title: '刷新令牌失败', icon: 'error' });
        reject(new Error('刷新令牌网络错误'));
      }
    });
  },
  
  /**
   * 通用请求方法，处理401错误并自动刷新令牌
   */
  request(options) {
    console.log('use request function');
    const roleData = this.globalData.roleData;
    const originalOptions = { ...options };
    const hardwareId = this.globalData.hardwareId || wx.getStorageSync('hardwareId') || this.genHardwareId();
    if (!this.globalData.hardwareId) {
      this.globalData.hardwareId = hardwareId;
      wx.setStorageSync('hardwareId', hardwareId);
    }
    // 合并并追加统一头部
    options.header = {
      ...(options.header || {}),
      ...(roleData && roleData.accessToken ? { 'Authorization': 'Bearer ' + roleData.accessToken } : {}),
      'content-type': 'application/json',
      'X-Hardware-Id': hardwareId
    };
    
    return new Promise((resolve, reject) => {
      // 发送请求
      wx.request({
        ...options,
        timeout: 120000, // 设置超时时间为2分钟
        success: (res) => {
          // 处理401错误
          if (res.statusCode === 401) {
            console.log('收到401错误，尝试刷新令牌...');
            wx.showToast({ title: '正在重新登录...', icon: 'loading' });
            // 直接调用刷新令牌和重试逻辑
            this.refreshTokenAndRetry(originalOptions, resolve, reject);
          } else if (res.statusCode >= 200 && res.statusCode < 300) {
            // 只对2xx状态码resolve
            resolve(res);
          } else {
            // 其他状态码reject，包含完整的响应信息
            const error = new Error(`请求失败: ${res.statusCode}`);
            error.statusCode = res.statusCode;
            error.response = res;
            error.data = res.data;
            reject(error);
          }
        },
        fail: (err) => {
          reject(err);
        },
        complete: (res) =>{
          console.log('complete respone:',res);
        }
      });
    });
  },
  
  // 初始化本地存储数据
  initStorageData() {
    this.globalData.mediaToken = wx.getStorageSync('mediaToken')
    // 尝试从本地存储获取最后登录角色
    this.globalData.lastLoginRole = wx.getStorageSync('lastLoginRole') || '顾客'; 
    // 尝试获取对应角色的数据
    let user = wx.getStorageSync('user');
    
    // 初始化用户数据对象
    if (!user || typeof user !== 'object') {
      user = {};
    }
    
    // 设置全局角色数据
    if (Object.keys(user).length > 0 && user[this.globalData.lastLoginRole]) {
      this.globalData.roleData = user[this.globalData.lastLoginRole];
      this.globalData.roleType = this.globalData.roleData.roleType;
    } else {
      // 创建默认角色数据
      const defaultRoleData = {
        role: this.globalData.lastLoginRole,
        nickName: '未登录',
        avatarUrl: '/assets/icons/default-avatar.png',
        accessToken: null,
        refreshToken: null
      };
      this.globalData.roleData = defaultRoleData;
    }
    
    // 判断是否已登录
    this.globalData.isLogin = !!this.globalData.roleData.refreshToken && !!this.globalData.roleData.accessToken;
    console.log('初始化完成 - 当前角色:', this.globalData.lastLoginRole, '是否登录:', this.globalData.isLogin);
    
    // 触发角色变化事件
    this.triggerRoleChange();
  },
  
//   // 检查更新
//   checkUpdate() {
//     const updateManager = wx.getUpdateManager()
//     updateManager.onCheckForUpdate(function(res) {
//       console.log('是否有新版本:', res.hasUpdate)
//     })
    
//     updateManager.onUpdateReady(function() {
//       wx.showModal({
//         title: '更新提示',
//         content: '新版本已经准备好，是否重启应用？',
//         success(res) {
//           if (res.confirm) {
//             updateManager.applyUpdate()
//           }
//         }
//       })
//     })

})

