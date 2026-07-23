// 地址库页面逻辑
Page({
  /**
   * 页面的初始数据
   */
  data: {
    // 当前激活的标签页（receiving: 收货地址, shipping: 发货地址）
    activeTab: 'receiving',
    // 是否从商品详情页跳转过来
    fromProductDetail: false,
    // 收货地址列表数据
    receivingAddresses: [
      
    ],
    // 发货地址列表数据
    shippingAddresses: [
      // 发货地址数据，暂时为空，实际项目中可根据需求添加
    ]
  },

  /**
   * 生命周期函数--监听页面加载
   */
  onLoad: function (options) {
    // 页面加载时的初始化逻辑
    // 从options中获取参数，判断是否从商品详情页跳转过来
    if (options.source === 'productDetail') {
      this.setData({
        fromProductDetail: true
      });
      // 如果指定了默认标签页，则设置
      if (options.defaultTab) {
        this.setData({
          activeTab: options.defaultTab
        });
      }
    }
  },

  /**
   * 生命周期函数--监听页面显示
   */
  onShow: function () {
    // 页面显示时重新请求地址列表数据
    this.fetchAddressList();
  },
  
  /**
   * 请求地址列表数据
   */
  fetchAddressList: function() {
    const app = getApp();
    
    // 显示加载提示
    wx.showLoading({
      title: '加载中',
    });
    
    // 使用app.request请求后端接口
    app.request({
      url: `${app.globalData.baseUrl}/role/accessAddressList`,
      method: 'POST',
      data: {}
    }).then(res => {
      // 成功处理Promise链
      console.log('地址列表请求成功:', res.data);
      
      // 关闭加载提示
      wx.hideLoading();
      
      // 获取地址数据
      const addresses = res.data && res.data.data ? res.data.data : [];
      
      // 根据当前激活的标签页过滤地址
      const { activeTab } = this.data;
      const receivingAddresses = addresses.filter(addr => addr.isReceivingAddress === true);
      const shippingAddresses = addresses.filter(addr => addr.isReceivingAddress === false);
      
      // 更新页面数据
      this.setData({
        receivingAddresses,
        shippingAddresses
      });
    }).catch(error => {
      // 错误处理
      console.error('地址列表请求失败:', error);
      
      // 关闭加载提示
      wx.hideLoading();
      
      // 显示错误提示
      wx.showToast({
        title: error.message || '加载失败',
        icon: 'none'
      });
    });
  },

  /**
   * 标签切换
   */
  switchTab: function (e) {
    const tab = e.currentTarget.dataset.tab;
    this.setData({
      activeTab: tab
    });
    // 标签切换时重新请求数据
    this.fetchAddressList();
  },



  /**
   * 添加地址
   * 根据当前激活的标签页决定是添加收货地址还是发货地址
   */
  addAddress: function () {
    const { activeTab } = this.data;
    // 根据当前激活的标签页设置isReceivingAddress参数
    // receiving标签页 -> isReceivingAddress=true
    // shipping标签页 -> isReceivingAddress=false
    const isReceivingAddress = activeTab === 'receiving';
    
    wx.navigateTo({
      url: `/subpages/addressList/createAddress/createAddress?isReceivingAddress=${isReceivingAddress}`
    });
  },

  /**
   * 编辑地址
   */
  editAddress: function (e) {
    const id = e.currentTarget.dataset.id;
    // 根据ID查找对应的地址对象
    const addressList = this.data[this.data.activeTab === 'receiving' ? 'receivingAddresses' : 'shippingAddresses'];
    const address = addressList.find(item => item.id === id);
    console.log('addressList:',addressList);
    console.log('address:',address);
    if (address) {
      // 跳转到编辑地址页面，并传递地址对象和地址类型
      wx.navigateTo({
        url: `./editAddress/editAddress?address=${encodeURIComponent(JSON.stringify(address))}&isReceivingAddress=${this.data.activeTab === 'receiving'}`
      });
    } else {
      wx.showToast({
        title: '未找到地址信息',
        icon: 'none'
      });
    }
  },

  /**
   * 删除地址
   */
  deleteAddress: function (e) {
    const id = e.currentTarget.dataset.id;
    const page = this; // 保存page实例引用，确保this指向正确
    
    wx.showModal({
      title: '确认删除',
      content: '确定要删除这个地址吗？',
      success: function(res) {
        if (res.confirm) {
          // 显示加载提示
          wx.showLoading({
            title: '删除中...',
          });
          
          // 获取app实例
          const app = getApp();
          
          // 使用app.request和promise链调用删除地址接口
          app.request({
            url: `${app.globalData.baseUrl}/role/deleteAddress`,
            method: 'POST',
            data: { id: id }
          })
          .then(res => {
            if (res.data && res.data.code === 200) {
              return new Promise((resolve) => {
                wx.showToast({
                  title: '删除成功',
                  icon: 'success',
                  success: resolve
                });
              });
            } else {
              throw new Error(res.data.message || '删除失败');
            }
          })
          .then(() => {
            // 删除成功后刷新地址列表
            return new Promise((resolve) => {
              setTimeout(() => {
                page.fetchAddressList(); // 使用保存的page实例引用
                resolve();
              }, 500);
            });
          })
          .catch(err => {
            console.error('删除地址失败:', err);
            wx.showToast({
              title: err.message || '网络错误，请重试',
              icon: 'none'
            });
          })
          .finally(() => {
            wx.hideLoading();
          });
        }
      }
    });
  },

  /**
   * 设置默认地址
   */
  setDefault: function (e) {
    const id = e.currentTarget.dataset.id;
    const page = this; // 保存page实例引用，确保this指向正确
    
    // 获取当前激活标签页的地址列表
    const addressList = this.data[this.data.activeTab === 'receiving' ? 'receivingAddresses' : 'shippingAddresses'];
    
    // 检查是否已有默认地址
    const hasDefaultAddress = addressList.some(item => item.isDefault === true && item.id !== id);
    
    // 显示不同的提示信息
    const message = hasDefaultAddress ? '旧默认地址，将取消默认' : '确定要设置为默认地址吗？';
    
    wx.showModal({
      title: '确认设置',
      content: message,
      success: function(res) {
        if (res.confirm) {
          // 显示加载提示
          wx.showLoading({
            title: '设置中...',
          });
          
          // 获取app实例
          const app = getApp();
          
          // 使用app.request和promise链调用设置默认地址接口
          app.request({
            url: `${app.globalData.baseUrl}/role/setDefault`,
            method: 'POST',
            data: { id: id }
          })
          .then(res => {
            if (res.data && res.data.code === 200) {
              return new Promise((resolve) => {
                wx.showToast({
                  title: '设置成功',
                  icon: 'success',
                  success: resolve
                });
              });
            } else {
              throw new Error(res.data.message || '设置失败');
            }
          })
          .then(() => {
            // 设置成功后刷新地址列表
            return new Promise((resolve) => {
              setTimeout(() => {
                page.fetchAddressList(); // 使用保存的page实例引用
                resolve();
              }, 500);
            });
          })
          .catch(err => {
            console.error('设置默认地址失败:', err);
            wx.showToast({
              title: err.message || '网络错误，请重试',
              icon: 'none'
            });
          })
          .finally(() => {
            wx.hideLoading();
          });
        }
      }
    });
  },

  /**
   * 使用地址按钮点击事件
   */
  useAddress: function(e) {
    const address = e.currentTarget.dataset.address;
    console.log('选择的地址:', address);
    
    // 首先确保全局变量设置成功，这是最可靠的方式
    const app = getApp();
    if (!app.globalData) {
      app.globalData = {};
      console.log('初始化app.globalData');
    }
    app.globalData.selectedAddress = address;
    console.log('已设置全局变量selectedAddress');
    
    // 然后返回上一页
    wx.navigateBack({
      delta: 1,
      success: function() {
        console.log('成功返回上一页');
        
        // 尝试通过事件通道发送（作为备用）
        try {
          const eventChannel = this.getOpenerEventChannel();
          if (eventChannel) {
            console.log('事件通道可用，尝试发送事件');
            eventChannel.emit('selectAddress', { address: address });
            console.log('事件发送完成');
          } else {
            console.log('事件通道不可用');
          }
        } catch (err) {
          console.error('事件通道操作出错:', err);
        }
      }.bind(this),
      fail: function(err) {
        console.error('返回上一页失败:', err);
      }
    });
  },

  /**
   * 页面上拉触底事件的处理函数
   */
  onReachBottom: function () {
    // 页面上拉加载更多的逻辑
    // 可以在这里实现分页加载地址列表
  },

  /**
   * 用户点击右上角分享
   */
  onShareAppMessage: function () {
    // 分享功能的实现
    return {
      title: '地址库',
      path: '/subpages/addressList/addressList'
    };
  }
});