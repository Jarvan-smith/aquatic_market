const app = getApp();
const mediaRequest = require('../../../utils/mediaRequest.js');

Page({
  // 数据定义
  data: {
    activeTab: 0, // 当前激活的标签页 0:审核中 1:未正常营业
    pendingCount: 0, // 审核中数量
    inactiveCount: 0, // 未正常营业数量
    businessList: [], // 商家列表
    selectedIndex: -1, // 选中的商家索引
    selectedBusiness: null, // 选中的商家对象
    pendingData: [], // 审核中数据
    inactiveData: [], // 未正常营业数据
    avatarPaths: {}, // 头像路径映射
    isLoading: false, // 加载状态
    hasMoreData: true, // 是否有更多数据
    pageSize: 9, // 每页加载的头像数量
    currentLoadIndex: 0, // 当前加载到的头像索引
    pageIndex: 0, // 当前页码索引
    needRefresh: false
  },

  // 页面加载
  onLoad: function() {
    // 显示全局加载提示
    wx.showLoading({ title: '加载中', mask: true });
    // 请求商家数据
    this.fetchBusinessData();
    // 初始化pageIndex
    this.setData({ pageIndex: 0 });
  },

  // 页面滚动事件处理（使用内置的页面生命周期方法）// 页面滚动监听
  onPageScroll: function(e) {
    const { pageIndex, currentLoadIndex, pageSize, businessList } = this.data;
    if (this.scrollCheckTimer) {
      clearTimeout(this.scrollCheckTimer);
    }
    
    this.scrollCheckTimer = setTimeout(() => {
      this.checkPaginationMarkers();
    }, 100);
  },

  // 检查是否滚动到分页标记
  checkPaginationMarkers: function() {
    if (this.data.isLoading || !this.data.hasMoreData) {
      
      return;
    }
    
    // 获取当前可视区域内的所有分页标记
    const query = wx.createSelectorQuery();
    query.selectAll('.pagination-marker').boundingClientRect();
    query.selectViewport().scrollOffset();
    query.exec(res => {
      if (res && res[0] && res[1]) {
        const markers = res[0];
        const scrollOffset = res[1];
        // 使用推荐的新API获取窗口高度
        const windowInfo = wx.getWindowInfo();
        const windowHeight = windowInfo.windowHeight;
        
        
        
        // 找出所有可见的分页标记
        let maxPageIndex = this.data.pageIndex;
        
        markers.forEach(marker => {
          // 确保pageIndex是有效的数字
          const pageIndexStr = marker.dataset.pageindex;
          const pageIndex = typeof pageIndexStr === 'string' ? parseInt(pageIndexStr) : 
                            typeof pageIndexStr === 'number' ? pageIndexStr : NaN;
          
          // 当标记顶部小于或等于窗口底部+100px的安全区域时认为可见
          const isVisible = marker.top <= windowHeight + 100;
          
          
          
          // 记录最大的有效pageIndex
          if (isVisible && !isNaN(pageIndex) && pageIndex > maxPageIndex) {
            maxPageIndex = pageIndex;
          }
        });
        
        // 如果找到更大的pageIndex，就更新它
        if (maxPageIndex > this.data.pageIndex) {
          
          this.setData({ pageIndex: maxPageIndex });
          // 调用加载下一批头像的方法
          this.loadNextBatchAvatars();
        } else {
          
        }
      }
    });
  },

  // 从服务器获取商家数据
  fetchBusinessData: function() {
    app.request({
      url: `${app.globalData.baseUrl}/role/enterpriseAccess`,
      method: 'POST',
      data: {}
    })
    .then(res => {
      // 处理审核中数据
      const pendingReview = Array.isArray(res.data['审核中']) ? res.data['审核中'] : [];
      // 处理未正常营业数据
      const pendingInactive = Array.isArray(res.data['未正常营业']) ? res.data['未正常营业'] : [];
      
      // 更新数据
      this.setData({
        pendingData: pendingReview,
        inactiveData: pendingInactive,
        pendingCount: pendingReview.length,
        inactiveCount: pendingInactive.length
      });
      
      // 确保全局缓存对象存在
      if (!app.globalData.tempMedia) {
        app.globalData.tempMedia = {};
      }
      
      // 加载当前标签页的数据
      this.loadBusinessList();
    })
    .catch(err => {
      console.error('获取商家数据失败:', err);
      wx.hideLoading();
      wx.showToast({
        title: '获取数据失败',
        icon: 'none'
      });
    });
  },

  // 加载商家列表
  loadBusinessList: function() {
    try {
      const isPending = this.data.activeTab === 0;
      const sourceData = isPending ? this.data.pendingData : this.data.inactiveData;
      
      // 转换数据格式
      const formattedData = sourceData.map(item => ({
        id: item.id ? item.id.toString() : '',
        name: item.nickName || '',
        type: item.roleType || '',
        avatarUrl: item.avatarUrl && typeof item.avatarUrl === 'string' ? item.avatarUrl.trim() : ''
      }));
      
      // 初始化头像路径映射，先从全局缓存中获取已有头像
      const avatarPaths = {};
      formattedData.forEach(item => {
        if (item.avatarUrl && app.globalData.tempMedia[item.avatarUrl]) {
          avatarPaths[item.avatarUrl] = app.globalData.tempMedia[item.avatarUrl];
        }
      });
      
      // 初始化pageIndex和currentLoadIndex
      const initialPageSize = 9;
      const initialPageIndex = 0;
      
      // 更新页面数据
      this.setData({
        businessList: formattedData,
        avatarPaths: avatarPaths,
        selectedIndex: -1,
        selectedBusiness: null,
        pageIndex: initialPageIndex,
        currentLoadIndex: 0,
        hasMoreData: formattedData.length > 0
      });
      
      
      
      // 数据加载完成后，立即加载首页9个头像
      this.loadFirstBatchAvatars();
    } catch (error) {
      
      wx.hideLoading();
      this.setData({ isLoading: false });
    }
  },

  // 加载首页9个头像
  loadFirstBatchAvatars: function() {
    this.setData({ isLoading: true });
    
    const { businessList } = this.data;
    const avatarsToLoad = businessList
      .slice(0, 9)
      .filter(item => item.avatarUrl && !this.data.avatarPaths[item.avatarUrl])
      .map(item => item.avatarUrl);
    
    if (avatarsToLoad.length === 0) {
      this.setData({ isLoading: false });
      wx.hideLoading();
      return;
    }
    
    // 批量加载首页头像
      this._loadAvatarBatch(avatarsToLoad, () => {
      const newIndex = Math.min(9, businessList.length);
      
      this.setData({
        currentLoadIndex: newIndex,
        isLoading: false
      });
      
      // 检查并加载第二批头像
        if (newIndex < businessList.length) {
        // 使用setTimeout确保UI更新完成后再加载
        setTimeout(() => {
          this.loadNextBatchAvatars();
        }, 100);
      }
      
      wx.hideLoading();
    });
  },

  // 加载下一批9个头像
  loadNextBatchAvatars: function() {
    const { businessList, currentLoadIndex, pageSize } = this.data;
    
    // 检查是否还有更多数据
    if (currentLoadIndex >= businessList.length) {
      this.setData({ hasMoreData: false });
      return;
    }
    
    // 确保pageSize是9
    const actualPageSize = 9;
    const endIndex = Math.min(currentLoadIndex + actualPageSize, businessList.length);
    
    
    this.setData({ isLoading: true });
    
    // 获取下一批需要加载的头像URL
    const nextBatch = businessList
      .slice(currentLoadIndex, endIndex)
      .filter(item => item.avatarUrl && !this.data.avatarPaths[item.avatarUrl])
      .map(item => item.avatarUrl);
    
    if (nextBatch.length === 0) {
      // 没有需要加载的新头像，但仍然按批次推进索引
      const newIndex = endIndex;
      
      this.setData({
        currentLoadIndex: newIndex,
        hasMoreData: newIndex < businessList.length,
        isLoading: false
      });
      return;
    }
    
    
    
    // 批量加载下一批头像
      this._loadAvatarBatch(nextBatch, () => {
        const newIndex = endIndex;
      this.setData({
        currentLoadIndex: newIndex,
        hasMoreData: newIndex < businessList.length,
        isLoading: false
      });
    });
  },

  // 批量加载头像 - 使用同步方式（串行处理）
  _loadAvatarBatch: function(urls, callback) {
    console.log('urls:',urls);
    // 使用processMediaResourcesSync进行串行同步处理
    mediaRequest.processMediaResourcesSync(urls, (results) => {
      
      // 收集成功加载的头像
      const newAvatarPaths = {};
      results.forEach(result => {
        if (result.success && result.tempFilePath) {
          newAvatarPaths[result.originalUrl] = result.tempFilePath;
        }
      });
      
      // 更新页面数据
      if (Object.keys(newAvatarPaths).length > 0) {
        try {
          this.setData({
            avatarPaths: { ...this.data.avatarPaths, ...newAvatarPaths }
          });
          
        } catch (e) {
        }
      }
      
      // 调用回调函数
      if (typeof callback === 'function') {
        callback();
      }
    }, { maxRetries: 0 }); // 不进行重试，失败就跳过
  },

  // 滚动到底部时触发
  onReachBottom: function() {
    // 只有在没有加载中和还有更多数据的情况下才加载
    if (!this.data.isLoading && this.data.hasMoreData) {
      this.loadNextBatchAvatars();
    }
  },

  // 切换标签页
  switchTab: function(e) {
    const tab = parseInt(e.currentTarget.dataset.tab);
    if (tab !== this.data.activeTab) {
      // 显示加载提示
      wx.showLoading({ title: '加载中', mask: true });
      
      this.setData({
        activeTab: tab,
        selectedIndex: -1,
        selectedBusiness: null,
        hasMoreData: true,
        currentLoadIndex: 0
      });
      
      // 重新加载数据和首页头像
      this.loadBusinessList();
    }
  },

  // 选择商家
  selectBusiness: function(e) {
    const index = e.currentTarget.dataset.index;
    const business = this.data.businessList[index];
    
    this.setData({
      selectedIndex: index,
      selectedBusiness: business
    });
    
    // 跳转到商家详情页面
    wx.navigateTo({
      url: `/subpages/auth/business-detail/index?id=${business.id}`
    });
  },

  // 页面卸载清理
  onUnload: function() {
    // 清理加载状态
    try {
      wx.hideLoading();
    } catch (e) {}
    
    // 清理定时器
    if (this.scrollCheckTimer) {
      clearTimeout(this.scrollCheckTimer);
      this.scrollCheckTimer = null;
    }
  },
  
  // 页面显示时触发
  onShow: function() {
    // 检查是否需要刷新数据
    if (this.data.needRefresh) {
      // 显示全局加载提示
      wx.showLoading({ title: '刷新中', mask: true });
      // 重新请求商家数据
      this.fetchBusinessData();
      // 重置刷新标志
      this.setData({ needRefresh: false });
    }
  }

});