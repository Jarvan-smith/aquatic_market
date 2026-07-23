const app = getApp();
// 引入mediaRequest工具处理图片
const mediaRequestUtil = require('../../utils/mediaRequest');

Page({
  /**
   * 页面的初始数据
   */
  data: {
    // 当前选中的订单状态
    currentStatus: '全部',
    // 订单状态列表
    statusList: ['全部', '待付款', '团购中', '待发货', '待收货', '待评价'],
    // 订单数据列表
    orders: [],
    // 完整订单数据（从profile页面接收的原始数据）
    allOrders: [],
    // 加载状态
    loading: false,
    // 是否有更多数据
    hasMore: true,
    // 当前页码
    currentPage: 1,
    // 每页数量
    pageSize: 10
  },

  /**
   * 生命周期函数--监听页面加载
   */
  onLoad: function (options) {
    // 从页面参数中获取订单状态
    if (options.status) {
      this.setData({
        currentStatus: options.status
      });
    }
  },

  /**
   * 生命周期函数--监听页面初次渲染完成
   */
  onReady: function () {

  },

  /**
   * 生命周期函数--监听页面显示
   */
  onShow: function () {
    // 获取eventChannel，用于接收来自profile页面的数据
    const eventChannel = this.getOpenerEventChannel();
    if (eventChannel) {
      // 监听receiveOrderData事件，接收订单数据
      eventChannel.on('receiveOrderData', (data) => {
        console.log('从profile页面接收到的订单数据:', data);
        if (data && data.orderList) {
          // 保存完整订单数据
          this.setData({
            allOrders: data.orderList
          });
          console.log('data.orderList：',data.orderList);
          // 根据当前选择的状态筛选数据
          this.filterOrdersByStatus(data.orderList);
        } else {
          // 如果没有接收到有效数据，显示空状态
          this.setData({
            orders: [],
            allOrders: [],
            hasMore: false,
            loading: false
          });
        }
      });
    } else {
      // 如果没有eventChannel，但之前已经保存了订单数据，使用这些数据重新筛选
      if (this.data.allOrders.length > 0) {
        this.filterOrdersByStatus(this.data.allOrders);
      } else {
        // 如果没有订单数据，显示空状态
        this.setData({
          orders: [],
          hasMore: false,
          loading: false
        });
      }
    }
    
    // 如果是从其他页面返回，重新加载数据
    if (this.data.needRefresh) {
      this.setData({ needRefresh: false });
      this.refreshOrders();
    }
  },

  /**
   * 生命周期函数--监听页面隐藏
   */
  onHide: function () {

  },

  /**
   * 生命周期函数--监听页面卸载
   */
  onUnload: function () {

  },

  /**
   * 页面相关事件处理函数--监听用户下拉动作
   */
  onPullDownRefresh: function () {
    this.refreshOrders();
  },

  /**
   * 页面上拉触底事件的处理函数
   */
  onReachBottom: function () {
    if (!this.data.loading && this.data.hasMore) {
      this.loadMoreOrders();
    }
  },

  /**
   * 返回上一页
   */
  onBack() {
    wx.navigateBack();
  },

  /**
   * 状态切换
   */
  onStatusChange(e) {
    const status = e.currentTarget.dataset.status;
    if (status === this.data.currentStatus) return;
    
    this.setData({
      currentStatus: status,
      currentPage: 1,
      orders: [],
      hasMore: true
    });
    
    // 使用保存的完整订单数据重新筛选
    if (this.data.allOrders.length > 0) {
      this.filterOrdersByStatus(this.data.allOrders);
    } else {
      // 如果没有保存的订单数据，显示提示
      this.loadOrders();
    }
  },

  /**
   * 根据当前状态筛选订单数据
   * @param {Array} allOrders - 所有订单数据
   */
  filterOrdersByStatus: function (allOrders) {
    // 根据当前选择的状态筛选数据
    let filteredOrders = allOrders;
    if (this.data.currentStatus !== '全部') {
      filteredOrders = allOrders.filter(order => {
        return String(order.orderStatus || '').trim() === this.data.currentStatus;
      });
    }
    
    // 转换订单数据格式，使其与order-card组件期望的格式匹配
    const formattedOrders = filteredOrders.map(order => {
      return {
        orderId: order.orderId,
        storeName: order.sallerName || '商家', // 使用sallerName作为storeName
        orderStatus: order.orderStatus,
        totalCount: order.quantity || 0,
        totalAmount: order.amountOrder || '0.00',
        originalImageUrl: order.imageUrl || '', // 保存原始URL
        // 转换为order-card组件期望的orderItems数组格式
        orderItems: [{
          id: order.orderId, // 使用orderId作为item的id
          productImage: '', // 先设为空，后续通过mediaRequest更新
          productName: order.productName,
          specName: '', // 原数据中没有规格信息
          quantity: order.quantity || 1
        }]
      };
    });
    
    // 先更新页面数据，图片后续异步更新
    this.setData({
      orders: formattedOrders,
      hasMore: false, // 因为我们已经获取了所有数据，所以没有更多数据了
      loading: false
    });
    
    // 异步处理图片URL，添加mediatoken
    this.processOrderImages(formattedOrders);
    
    // 隐藏加载提示
    wx.hideLoading();
  },
  
  /**
   * 异步处理订单图片URL，使用mediaRequest添加mediatoken
   * @param {Array} orders - 订单数据数组
   */
  processOrderImages: function (orders) {
    if (!orders || orders.length === 0) return;
    
    console.log('开始处理订单图片，订单数量:', orders.length);
    
    // 为每个订单处理图片
    orders.forEach((order, orderIndex) => {
      if (order.originalImageUrl) {
        console.log(`处理第${orderIndex + 1}个订单的图片:`, order.originalImageUrl);
        
        // 使用mediaRequest请求图片并添加mediatoken (Promise方式)
        mediaRequestUtil.requestMediaResource(order.originalImageUrl)
          .then(tempFilePath => {
            console.log('图片请求成功，获取到临时文件路径:', tempFilePath);
            // 更新图片URL
            const newOrders = [...this.data.orders];
            newOrders[orderIndex].orderItems[0].productImage = tempFilePath;
            this.setData({
              orders: newOrders
            });
          })
          .catch(error => {
            console.error('图片请求失败:', error.message);
            // 失败时使用原始URL
            const newOrders = [...this.data.orders];
            newOrders[orderIndex].orderItems[0].productImage = order.originalImageUrl;
            this.setData({
              orders: newOrders
            });
          });
      } else {
        console.log(`第${orderIndex + 1}个订单没有图片URL`);
        // 如果没有图片URL，保持为空
        const newOrders = [...this.data.orders];
        newOrders[orderIndex].orderItems[0].productImage = '';
        this.setData({
          orders: newOrders
        });
      }
    });
  },

  /**
   * 加载订单数据 - 现在仅显示提示，不再请求服务端
   */
  loadOrders: function () {
    this.setData({
      orders: [],
      hasMore: false,
      loading: false
    });
    
    wx.showToast({
      title: '请从"我的"页面进入查看订单',
      icon: 'none'
    });
    
    // 停止下拉刷新
    wx.stopPullDownRefresh();
  },

  /**
   * 刷新订单数据
   */
  refreshOrders: function() {
    this.setData({
      currentPage: 1,
      orders: [],
      hasMore: true
    });
    
    // 使用保存的完整订单数据重新筛选
    if (this.data.allOrders.length > 0) {
      this.filterOrdersByStatus(this.data.allOrders);
    } else {
      // 如果没有保存的订单数据，显示提示
      this.loadOrders();
    }
  },

  /**
   * 加载更多订单数据
   * 注意：如果使用了profile页面传递的数据，这个方法不会被调用，因为hasMore会被设置为false
   */
  loadMoreOrders: function() {
    if (this.data.loading || !this.data.hasMore) return;
    
    this.setData({
      currentPage: this.data.currentPage + 1
    });
    
    this.loadOrders();
  },

  /**
   * 订单点击事件
   */
  onOrderClick: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 跳转到订单详情页
    wx.showToast({
      title: '查看订单详情功能待实现',
      icon: 'none'
    });
  },

  /**
   * 确认收货
   */
  onConfirmReceipt: function(e) {
    const orderId = e.detail.orderId;
    const that = this;
    
    wx.showModal({
      title: '确认收货',
      content: '请确认您已收到商品',
      success(res) {
        if (res.confirm) {
          // TODO: 调用确认收货接口
          wx.showToast({
            title: '确认收货成功',
            icon: 'success'
          });
          that.setData({ needRefresh: true });
        }
      }
    });
  },

  /**
   * 查看物流
   */
  onViewLogistics: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 跳转到物流详情页
    wx.showToast({
      title: '查看物流功能待实现',
      icon: 'none'
    });
  },

  /**
   * 申请退款
   */
  onApplyRefund: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 跳转到退款申请页
    wx.showToast({
      title: '申请退款功能待实现',
      icon: 'none'
    });
  },

  /**
   * 支付订单
   */
  onPayOrder: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 调用支付接口
    wx.showToast({
      title: '支付功能待实现',
      icon: 'none'
    });
  },
  /**
   * 再次拼单
   */
  onAgainGroup: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 跳转到再次拼单页面
    wx.showToast({
      title: '再次拼单功能待实现',
      icon: 'none'
    });
  },

  /**
   * 评价返现
   */
  onReviewReward: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 跳转到评价页面
    wx.showToast({
      title: '评价功能待实现',
      icon: 'none'
    });
  },

  /**
   * 更多操作
   */
  onMoreActions: function(e) {
    const orderId = e.detail.orderId;
    // TODO: 显示更多操作菜单
    wx.showToast({
      title: '更多操作功能待实现',
      icon: 'none'
    });
  }
});
