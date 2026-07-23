// 获取应用实例
const app = getApp()
Page({
  data: {
    keyword: '',
    products: [],
    loading: false,
    hasMore: true,
    currentPage: 1,
    totalPages: 1,
    sortBy: 'sales', // 默认为销量排序
    priceSortOrder: 'asc' // 价格排序顺序: asc升序, desc降序
  },

  onLoad: function(options) {
    // 获取从搜索建议页面传递的关键词
    if (options.keyword) {
      this.setData({
        keyword: options.keyword
      });
      // 自动执行搜索
      this.searchProducts();
    }
  },

  /**
   * 清除关键词
   */
  onClearKeyword: function() {
    this.setData({
      keyword: '',
      products: [],
      hasMore: false
    });
  },

  /**
   * 点击搜索框，返回搜索商品页面
   */
  onSearchBoxTap: function() {
    wx.navigateTo({
      url: '/pages/index/search-suggestion/search-suggestion'
    });
  },

  /**
   * 按销量排序
   */
  onSortBySales: function() {
    if (this.data.sortBy === 'sales') return;
    
    this.setData({
      sortBy: 'sales',
      products: [],
      currentPage: 1,
      hasMore: true
    });
    
    this.searchProducts();
  },

  /**
   * 固定头部触摸事件处理，防止滚动穿透
   */
  onFixedHeaderTouchMove: function(e) {
    // 阻止事件冒泡和默认行为，防止下方滚动视图滚动
    return false;
  },

  /**
   * 按价格排序
   */
  onSortByPrice: function() {
    // 切换价格排序顺序
    const newOrder = this.data.sortBy === 'price' && this.data.priceSortOrder === 'asc' ? 'desc' : 'asc';
    
    this.setData({
      sortBy: 'price',
      priceSortOrder: newOrder,
      products: [],
      currentPage: 1,
      hasMore: true
    });
    
    this.searchProducts();
  },

  /**
   * 打开筛选面板
   */
  onFilter: function() {
    // 筛选功能暂时未实现，后续可根据需求添加
    wx.showToast({
      title: '筛选功能开发中',
      icon: 'none'
    });
  },

  /**
   * 搜索商品
   */
  searchProducts: function() {
    const { keyword, currentPage, sortBy, priceSortOrder } = this.data;
    if (!keyword.trim()) {
      return;
    }

    this.setData({
      loading: true
    });
    console.log('currentPage:',currentPage);
    // 打印关键词（不再需要解码）
    console.log('keyword:',keyword);
    const app = getApp();
    app.request({
      url: app.globalData.baseUrl+'/search/product',
      method: 'POST',
      data: {
        keyWords: keyword,
        offset: (currentPage-1)*10,
        limit: 10,
        sortType: sortBy === 'sales' ? 'orderbysales' : 'orderbyprice'
      }
    }).then((res) => {
      console.log('res.data.data:',res.data.data);
      if (res && res.statusCode === 200) {
        const rawProducts = res.data.data || [];
        // 处理产品数据，清理imageUrl并赋值给mainImage
        const products = rawProducts.map(product => {
          // 清理imageUrl中的额外空格和反引号
          let imageUrl = product.imageUrl;
          if (typeof imageUrl === 'string') {
            // 移除首尾空格和反引号
            imageUrl = imageUrl.trim().replace(/^`|`$/g, '');
          }
          return {
            ...product,
            // 将清理后的imageUrl赋值给mainImage，供product-list组件使用
            mainImage: imageUrl,
            // 确保salesVolume字段存在，与组件中的引用保持一致
            salesVolume: product.sales
          };
        });
        // 根据返回的数据是否少于请求数量来判断是否还有更多数据
        // 如果服务端返回的数据少于请求的10条，说明没有更多数据了
        const hasMore = products.length === 10;
        // 这里不再基于当前返回数据计算totalPages，而是使用更合理的方式
        this.setData({
          products: currentPage === 1 ? products : [...this.data.products, ...products],
          hasMore: hasMore
        });
      }
    }).catch((error) => {
      wx.showToast({
        title: error?.message || '搜索失败',
        icon: 'none'
      });
    }).finally(() => {
      this.setData({
        loading: false
      });
    });
  },

  /**
   * 加载更多商品
   */
  onLoadMore: function() {
    if (!this.data.hasMore || this.data.loading) return;
    
    this.setData({
      currentPage: this.data.currentPage + 1
    });
    
    this.searchProducts();
  },

  /**
   * 处理商品点击
   */
  onProductTap: function(e) {
    // 从自定义事件中获取商品ID
    const { productId } = e.detail;
    if (productId) {
      wx.navigateTo({
        url: `../../sell/product-detail/index?productId=${productId}`
      });
    }
  },
  onBack: function() {
    wx.navigateBack();
  }
});