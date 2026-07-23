// 切换角色页面逻辑
// 导入媒体请求工具
const mediaRequest = require('../../../utils/mediaRequest.js');

Page({
  data: {
    roleList: [], // 用户所有角色列表
    currentRoleKey: '', // 当前选中的角色键
    currentRoleData: null, // 当前角色数据
    isLoading: false,
    avatarTempPaths: {} // 存储头像临时路径的映射
  },

  onLoad: function() {
    this.loadUserRoles();
  },

  // 加载用户所有角色
  loadUserRoles: function() {
    try {
      // 从本地存储获取用户角色数据
      const user = wx.getStorageSync('user') || {};
      const lastLoginRole = wx.getStorageSync('lastLoginRole') || '';
      
      // 转换为数组格式，便于页面渲染
      const roleList = [];
      let currentRoleKey = lastLoginRole;
      let currentRoleData = null;
      
      // 遍历用户所有角色
      Object.keys(user).forEach(roleKey => {
        const roleData = user[roleKey];
        roleList.push({
          key: roleKey,
          data: roleData
        });
        
        // 设置当前角色
        if (roleKey === lastLoginRole) {
          currentRoleData = roleData;
        }
      });
      
      this.setData({
        roleList: roleList,
        currentRoleKey: currentRoleKey,
        currentRoleData: currentRoleData
      });
      
      // 加载所有头像
      this.loadAllAvatars();
    } catch (e) {
      console.error('获取用户角色失败:', e);
    }
  },
  
  // 加载所有角色的头像
  loadAllAvatars: function() {
    const avatarTempPaths = {};
    const promises = [];
    
    // 为每个角色创建头像请求Promise
    this.data.roleList.forEach(roleItem => {
      const avatarUrl = roleItem.data.avatarUrl;
      if (avatarUrl) {
        promises.push(
          mediaRequest.requestMediaResource(avatarUrl)
            .then(tempPath => {
              avatarTempPaths[avatarUrl] = tempPath;
            })
            .catch(error => {
              console.error('加载头像失败:', error);
              // 失败时使用默认头像路径
              avatarTempPaths[avatarUrl] = '/assets/icons/default-avatar.png';
            })
        );
      }
    });
    
    // 等待所有头像加载完成后更新数据
    Promise.all(promises).then(() => {
      this.setData({
        avatarTempPaths: avatarTempPaths
      });
    });
  },

  // 角色选择处理
  onRoleSelect: function(e) {
    const roleKey = e.currentTarget.dataset.key;
    
    // 如果选择的是当前角色，不做处理
    if (roleKey === this.data.currentRoleKey) {
      return;
    }
    
    const roleItem = this.data.roleList.find(item => item.key === roleKey);
    if (!roleItem) return;
    
    wx.showModal({
      title: '切换角色',
      content: '确定要切换为"' + roleItem.data.nickName + '"角色吗？',
      success: (res) => {
        if (res.confirm) {
          this.switchRole(roleKey, roleItem.data);
        }
      }
    });
  },

  // 导航到商家入驻页面
  onAddRoleTap: function() {
    wx.navigateTo({url: '../../auth/business-register/business-register'})
  },

  // 切换角色
  switchRole: function(roleKey, roleData) {
    if (this.data.isLoading) return;
    
    this.setData({ isLoading: true });
    
    try {
      const loginRequest =require('../../../utils/loginRequest.js')
      loginRequest(roleKey);
      // 模拟角色切换请求
      setTimeout(() => {
        this.setData({ 
          isLoading: false,
          currentRoleKey: roleKey,
          currentRoleData: roleData
        });
        
        // 显示切换成功提示
        wx.showToast({
          title: '角色切换成功',
          icon: 'success',
          duration: 1500,
          success: () => {
            // 延迟返回上一页
            setTimeout(() => {
              wx.navigateBack();
            }, 1500);
          }
        });
      }, 800);
    } catch (e) {
      console.error('切换角色失败:', e);
      this.setData({ isLoading: false });
      wx.showToast({ title: '切换失败', icon: 'error' });
    }
  },

  // 返回上一页
  onBackTap: function() {
    wx.navigateBack();
  }
});