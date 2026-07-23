// 搜索建议页面 - 使用小程序标准样式
Page({
  data: {
    keyword: '',
    recentSearches: [],
    MAX_RECENT_SEARCHES: 20
  },

  /**
   * 页面加载
   */
  onLoad: function() {
    // 加载最近搜索记录
    this.loadRecentSearches();
  },

  /**
   * 加载最近搜索记录
   */
  loadRecentSearches: function() {
    try {
      const recentSearches = wx.getStorageSync('recentSearches') || [];
      this.setData({
        recentSearches: recentSearches
      });
    } catch (e) {
      console.error('加载最近搜索记录失败:', e);
    }
  },

  /**
   * 保存最近搜索记录
   */
  saveRecentSearch: function(keyword) {
    if (!keyword || keyword.trim() === '') return;
    
    let recentSearches = this.data.recentSearches;
    
    // 移除已存在的相同关键词（避免重复）
    recentSearches = recentSearches.filter(item => item !== keyword);
    
    // 将新关键词添加到开头（LRU策略，最近使用的在最前面）
    recentSearches.unshift(keyword);
    
    // 限制最大长度
    if (recentSearches.length > this.data.MAX_RECENT_SEARCHES) {
      recentSearches = recentSearches.slice(0, this.data.MAX_RECENT_SEARCHES);
    }
    
    // 保存到存储
    try {
      wx.setStorageSync('recentSearches', recentSearches);
      this.setData({
        recentSearches: recentSearches
      });
    } catch (e) {
      console.error('保存最近搜索记录失败:', e);
    }
  },

  /**
   * 输入框内容变化
   */
  onInput: function(e) {
    this.setData({
      keyword: e.detail.value
    });
  },

  /**
   * 搜索确认
   */
  onSearch: function() {
    const keyword = this.data.keyword.trim();
    if (!keyword) {
      wx.showToast({
        title: '请输入关键词',
        icon: 'none'
      });
      return;
    }
    
    // 保存到最近搜索
    this.saveRecentSearch(keyword);
    
    // 跳转到搜索结果页并传递关键词
    // 直接传递未编码的关键词，因为不需保密且现代浏览器和小程序能较好支持中文URL参数
    wx.navigateTo({
      url: `/pages/index/search/index?keyword=${keyword}`
    });
  },

  /**
   * 点击最近搜索项
   */
  onRecentSearchTap: function(e) {
    const keyword = e.currentTarget.dataset.keyword;
    this.setData({
      keyword: keyword
    });
    this.saveRecentSearch(keyword);
    
    // 跳转到搜索结果页
    // 直接传递未编码的关键词，因为不需保密且现代浏览器和小程序能较好支持中文URL参数
    wx.navigateTo({
      url: `/pages/index/search/index?keyword=${keyword}`
    });
  },

  /**
   * 删除单个最近搜索项
   */
  onDeleteRecentSearch: function(e) {
    const index = e.currentTarget.dataset.index;
    let recentSearches = this.data.recentSearches;
    recentSearches.splice(index, 1);
    
    try {
      wx.setStorageSync('recentSearches', recentSearches);
      this.setData({
        recentSearches: recentSearches
      });
    } catch (e) {
      console.error('删除最近搜索记录失败:', e);
    }
  },

  /**
   * 删除所有最近搜索项
   */
  onClearAllRecentSearches: function() {
    wx.showModal({
      title: '确认删除',
      content: '确定要删除所有最近搜索记录吗？',
      success: (res) => {
        if (res.confirm) {
          try {
            wx.removeStorageSync('recentSearches');
            this.setData({
              recentSearches: []
            });
          } catch (e) {
            console.error('清除所有最近搜索记录失败:', e);
          }
        }
      }
    });
  },

  /**
   * 返回上一页
   */
  onBack: function() {
    wx.navigateBack();
  }
});