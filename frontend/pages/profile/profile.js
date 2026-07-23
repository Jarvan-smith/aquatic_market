// pages/profile/profile.js
/**
 * 个人中心页面逻辑
 * 负责用户信息展示、订单状态管理和功能导航
 */
const app = getApp()
// 导入媒体资源请求工具
const mediaRequest = require('../../utils/mediaRequest');

Page({
    /**
     * 页面的初始数据
     * @property {Object} roleData - 用户信息
     * @property {Object} orderCounts - 订单状态计数
     */
    data: {
        roleData: app.globalData.roleData || {},
        orderCounts: {
            pendingPayment: 0,
            grouping: 0,
            pendingShipment: 0,
            pendingReceipt: 0,
            pendingReview: 0
        },
        avatarTempPath: '', // 存储头像的临时文件路径
        orderList: [] // 保存完整的订单列表数据
    },

    /**
     * 生命周期函数--监听页面加载
     * 从本地存储获取用户信息
     */
    onLoad(options) {
        // 确保roleData不为null且有默认头像
        const roleData = app.globalData.roleData || {};
        // 如果没有头像地址，设置默认头像
        if (!roleData.avatarUrl) {
          roleData.avatarUrl = '/assets/icons/default-avatar.png';
        }
        
        this.setData({ roleData: roleData });
        // 注意：头像资源在onShow时通过refreshroleData加载，避免重复请求
    },

    /**
     * 生命周期函数--监听页面显示
     * 刷新用户信息和订单数据
     */
    onShow() {
        this.refreshroleData();
        this.refreshOrderCounts();
        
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
     * 刷新用户信息
     */
    refreshroleData() {
        // 使用角色名作为键获取对应的角色数据
        const roleData = app.globalData.roleData || {};
        // 如果没有头像地址，设置默认头像
        if (!roleData.avatarUrl) {
          roleData.avatarUrl = '/assets/icons/default-avatar.png';
        }
        console.log('profile: roleData.avatarUrl:', roleData.avatarUrl);
        this.setData({ roleData: roleData });
        // 请求头像资源
        this.loadAvatarImage(roleData.avatarUrl);
    },
    
    /**
     * 加载头像图片
     * @param {String} avatarUrl - 头像URL
     */
    loadAvatarImage(avatarUrl) {
        if (!avatarUrl) {
            console.log('profile: 头像URL为空');
            return;
        }
        
        console.log('profile: 开始加载头像:', avatarUrl);
        
        // 使用媒体资源请求工具获取临时文件路径
        mediaRequest.requestMediaResource(avatarUrl)
            .then(tempFilePath => {
                this.setData({
                    avatarTempPath: tempFilePath
                });
            })
            .catch(error => {
                console.error('profile: 头像加载失败:', error);
                // 加载失败时使用默认头像
                this.setData({
                    avatarTempPath: '/assets/icons/default-avatar.png'
                });
            });
    },

    /**
     * 刷新订单状态计数
     * 调用后端API获取订单列表，并计算各状态的订单数量
     */
    refreshOrderCounts() {
        const app = getApp();
        
        // 显示加载提示
        wx.showLoading({
            title: '加载中...',
        });
        
        // 调用后端buyerOrderList接口获取订单数据
        app.request({
            url: `${app.globalData.baseUrl}/order/buyerOrderList`,
            method: 'POST'
        })
        .then(res => {
            console.log('订单列表API响应:', res);
            
            // 初始化订单计数
            const counts = {
                pendingPayment: 0,
                grouping: 0, // 独立的团购中计数器
                pendingShipment: 0,
                pendingReceipt: 0,
                pendingReview: 0
            };
            
            // 检查响应数据结构
                if (res && res.data && res.data.code === 200 && res.data.data) {
                    const orderList = res.data.data;
                    console.log('订单列表数据:', orderList);
                    console.log('订单总数:', Array.isArray(orderList) ? orderList.length : 0);
                    
                    // 保存完整的订单列表数据
                    this.setData({
                        orderList: orderList
                    });
                
                // 确保orderList是数组
                if (Array.isArray(orderList)) {
                    // 根据订单状态统计数量
                    orderList.forEach((order, index) => {
                        console.log(`订单${index}状态:`, order.orderStatus);
                        
                        // 获取订单状态（确保是字符串）
                        const status = String(order.orderStatus || '').trim();
                        console.log(`处理后的订单${index}状态:`, status);
                        
                        switch (status) {
                            case '待付款':
                                counts.pendingPayment++;
                                console.log('待付款订单计数+1');
                                break;
                            case '团购中':
                                // 团购中使用独立计数器
                                counts.grouping++;
                                console.log('团购中订单计数+1');
                                break;
                            case '待发货':
                                counts.pendingShipment++;
                                console.log('待发货订单计数+1');
                                break;
                            case '待收货':
                                counts.pendingReceipt++;
                                console.log('待收货订单计数+1');
                                break;
                            case '已完成':
                                counts.pendingReview++;
                                console.log('已完成订单计数+1');
                                break;
                            default:
                                console.log(`未知订单状态: ${status}，未计入统计`);
                                break;
                        }
                    });
                } else {
                    console.error('订单列表不是数组:', typeof orderList);
                }
            } else {
                console.error('响应数据结构不符合预期:', res);
            }
            
            console.log('最终订单统计:', counts);
            
            // 更新页面数据
            this.setData({
                orderCounts: counts
            });
        })
        .catch(err => {
            console.error('获取订单列表失败:', err);
            wx.showToast({
                title: '获取订单信息失败',
                icon: 'error'
            });
        })
        .finally(() => {
            // 隐藏加载提示
            wx.hideLoading();
        });
    },

    /**
     * 导航到地址管理页面
     */
    navigateToAddress() {
        wx.navigateTo({
            url: '/subpages/addressList/addressList'
        });
    },

    /**
     * 导航到设置页面
     */
    navigateToSetting() {
        wx.navigateTo({
            url: '/subpages/setting/index'
        });
    },

    /**
     * 导航到商家入驻页面
     */
    navigateToBusinessRegister() {
        wx.navigateTo({
            url: '/subpages/auth/business-register/business-register'
        });
    },

    /**
     * 导航到用户信息编辑页面（修改头像和昵称）
     */
    navigateToUserEdit() {
        wx.navigateTo({
            url: '/subpages/setting/edit-profile/edit-profile'
        });
    },

    /**
     * 导航到我的钱包页面
     */
    navigateToWallet() {
        wx.navigateTo({
            url: '/subpages/wallet/index'
        });
    },

    /**
     * 导航到所有订单页面
     */
    navigateToAllOrders() {
        wx.navigateTo({
            url: '/pages/orders/index?status=全部',
            success: (res) => {
                // 向买家订单页面传递订单数据
                res.eventChannel.emit('receiveOrderData', {
                    orderList: this.data.orderList
                });
            }
        });
    },

    /**
     * 导航到指定类型订单列表
     * @param {Object} e - 事件对象，包含订单类型
     */
    navigateToOrderList(e) {
        const type = e.currentTarget.dataset.type;
        let status = '全部';
        
        // 根据type映射到对应的订单状态
        switch (type) {
            case 'pendingPayment':
                status = '待付款';
                break;
            case 'grouping':
                status = '团购中';
                break;
            case 'pendingShipment':
                status = '待发货';
                break;
            case 'pendingReceipt':
                status = '待收货';
                break;
            case 'pendingReview':
                status = '待评价';
                break;
        }
        
        wx.navigateTo({
            url: `/pages/orders/index?status=${status}`,
            success: (res) => {
                // 向买家订单页面传递订单数据
                res.eventChannel.emit('receiveOrderData', {
                    orderList: this.data.orderList
                });
            }
        });
    },

    /**
     * 导航到商品收藏页面
     */
    navigateToCollection() {
        wx.navigateTo({
            url: '/subpages/collection/index'
        });
    },

    /**
     * 导航到商家关注页面
     */
    navigateToShopFollow() {
        wx.navigateTo({
            url: '/subpages/follow/index'
        });
    },

    /**
     * 导航到浏览历史页面
     */
    navigateToBrowseHistory() {
        wx.navigateTo({
            url: '/subpages/history/index'
        });
    },

    /**
     * 导航到退款售后页面
     */
    navigateToRefund() {
        wx.navigateTo({
            url: '/subpages/refund/index'
        });
    },

    /**
     * 导航到钱包页面
     */
    navigateToWallet() {
        wx.navigateTo({
            url: '/subpages/wallet/index'
        });
    },

    /**
     * 页面相关事件处理函数--监听用户下拉动作
     */
    onPullDownRefresh() {
        this.refreshroleData();
        this.refreshOrderCounts();
        wx.stopPullDownRefresh();
    }
})