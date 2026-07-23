const app = getApp();
app.initStorageData();

Component({
  data: {
    selected: 0,
    color: '#888888',
    selectedColor: '#3c4faf',
    backgroundColor: '#ffffff',
    list: []
  },
  
  // 旧版本生命周期方法定义方式
  attached() {
    this.handleAttached();
  },
  detached() {
    this.handleDetached();
  },
  show() {
    this.handleShow();
  },
  
  // 新版本生命周期方法定义方式
  lifetimes: {
    attached() {
      this.handleAttached();
    },
    detached() {
      this.handleDetached();
    },
    show() {
      this.handleShow();
    }
  },
  
  methods: {
    // 实现生命周期实际逻辑的方法
    handleAttached() {
      // 从全局状态恢复数据
      if (app.globalData.tabBarState && app.globalData.tabBarState.list.length > 0) {
        this.setData({
          list: app.globalData.tabBarState.list,
          selected: app.globalData.tabBarState.selected || 0
        });
      } else {
        this.updateTabBarList();
      }
      
      // 监听全局角色变化
      if (app && app.onRoleChange) {
        this.roleObserver = app.onRoleChange(() => {
          this.updateTabBarList();
        });
      }
      
      // 监听全局tabBar选中状态变化
      this.selectedObserver = this.createSelectedObserver();
      
      // 初始化时也同步一下选中状态
      this.handleShow();
    },
    
    handleDetached() {
      // 清理监听器
      if (this.roleObserver) {
        this.roleObserver();
        this.roleObserver = null;
      }
      if (this.selectedObserver) {
        this.selectedObserver();
        this.selectedObserver = null;
      }
    },
    
    // 创建全局选中状态变化的监听器
    createSelectedObserver() {
      let lastSelected = app.globalData.tabBarState?.selected || 0;
      
      // 检查是否支持setInterval（微信小程序环境中应该支持）
      if (typeof setInterval !== 'function') {
        console.warn('setInterval is not available, cannot observe selected state changes');
        return null;
      }
      
      // 设置一个定时器定期检查选中状态变化
      const intervalId = setInterval(() => {
        const currentSelected = app.globalData.tabBarState?.selected || 0;
        if (currentSelected !== lastSelected) {
          this.setData({
            selected: currentSelected
          });
          lastSelected = currentSelected;
        }
      }, 100); // 每100毫秒检查一次
      
      // 返回一个清理函数
      return () => {
        clearInterval(intervalId);
      };
    },
    
    handleShow() {
      // 每次显示时从全局状态同步选中状态
      if (app.globalData.tabBarState) {
        this.setData({
          selected: app.globalData.tabBarState.selected
        });
      }
    },
    
    updateTabBarList() {
      if (!app || !app.globalData) {
        console.warn('App instance or globalData not available');
        this.setData({
          list: []
        });
        return;
      }
      const roleType = app.globalData.roleType || '顾客'; // 默认为顾客
      
      let tabBarList = [];
      
      // 初始化通用的tabbar列表结构
      const baseTabBarList = {
        home: {
          pagePath: '/pages/index/index',
          text: '首页',
          iconPath: '/assets/icons/home.png',
          selectedIconPath: '/assets/icons/home-active.png'
        },
        booking: {
          pagePath: '/pages/booking/booking',
          text: '预订',
          iconPath: '/assets/icons/booking.png',
          selectedIconPath: '/assets/icons/booking-active.png'
        },
        activity: {
          pagePath: '/pages/activity/activity',
          text: '活动',
          iconPath: '/assets/icons/activity.png',
          selectedIconPath: '/assets/icons/activity-active.png'
        },
        message: {
          pagePath: '/pages/message/message',
          text: '消息',
          iconPath: '/assets/icons/message.png',
          selectedIconPath: '/assets/icons/message-active.png'
        },
        profile: {
          pagePath: '/pages/profile/profile',
          text: '我的',
          iconPath: '/assets/icons/profile.png',
          selectedIconPath: '/assets/icons/profile-active.png'
        },
        sell: {
          pagePath: '/pages/sell/sell',
          text: '卖出',
          iconPath: '/assets/icons/sell.png',
          selectedIconPath: '/assets/icons/sell-active.png'
        },
        operation: {
          pagePath: '/pages/operation/operation',
          text: '运维',
          iconPath: '/assets/icons/opration.png',
          selectedIconPath: '/assets/icons/opration-active.png' // 使用相同图标，因为没有专用激活图标
        }
      };
      
      // 根据角色选择不同的tab组合
      switch (roleType) {
        case '顾客':
          tabBarList = [
            baseTabBarList.home,
            baseTabBarList.booking,
            baseTabBarList.activity,
            baseTabBarList.message,
            baseTabBarList.profile
          ];
          break;
        case '运维':
          tabBarList = [
            baseTabBarList.home,
            baseTabBarList.activity,
            baseTabBarList.operation,
            baseTabBarList.message,
            baseTabBarList.profile
          ];
          break;
        default:
          // 默认使用顾客角色的tabbar列表
          tabBarList = [
            baseTabBarList.home,
            baseTabBarList.booking,
            baseTabBarList.sell,
            baseTabBarList.message,
            baseTabBarList.profile
          ];
      }
      
      // 更新全局状态
      app.globalData.tabBarState.list = tabBarList;
      
      this.setData({
        list: tabBarList
      });
    },
    
    switchTab(e) {
      // 参数验证
      if (!e || !e.currentTarget || !e.currentTarget.dataset) {
        console.error('无效的switchTab事件参数:', e);
        return;
      }
      
      const data = e.currentTarget.dataset;
      const url = data.path;
      
      if (!url) {
        console.error('switchTab中未提供URL');
        return;
      }
      wx.switchTab({
        url: url
      });
    }
  }
});