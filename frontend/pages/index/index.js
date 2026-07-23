// 获取应用实例
const app = getApp()
Page({
  data: {
    // 首页筛选与列表
    searchKeyword: '',
    products: [],
    displayProducts: [],
    loading: false,
    hasMore: true,
    currentPage: 1,
    totalPages: 0,
    pageSize: 6,
    // 分类选项状态
    selectedDetailType: '活鲜', // 默认选中活鲜
    selectedProductType: '咸水', // 默认选中咸水
    // 图片加载完成状态
    imagesLoaded: false,
    // 兼容旧字段
    roleData: {},
    hasroleData: false,
    canIUse: wx.canIUse('button.open-type.getroleData')
  },
  onLoad: function () {
    app.initStorageData()
    // 记录首屏加载开始时间
    const startTime = Date.now();
    console.log('首屏加载开始时间:', startTime);
    // 首次加载热售商品
    this.getProductsByStatus(1).then(result => {
      // 记录首屏加载结束时间
      const endTime = Date.now();
      const loadTime = endTime - startTime;
      console.log('首屏加载结束时间:', endTime);
      console.log('首屏加载耗时:', loadTime, '毫秒');
      
      // 不再自动加载下一页，等待图片加载完成后由onImagesLoaded事件触发
    }).catch(err => {
      // 即使失败也记录结束时间
      const endTime = Date.now();
      const loadTime = endTime - startTime;
      console.log('首屏加载失败，耗时:', loadTime, '毫秒');
      console.error('加载商品失败:', err);
    });
  },
  
  // 图片加载完成事件处理
  onImagesLoaded: function (e) {
    console.log('首页图片加载完成');
    this.setData({ imagesLoaded: true });
    
    // 图片加载完成后，检查是否可以加载下一页
    const canLoadMore = !this.data.loading && this.data.hasMore;
    if (canLoadMore) {
      console.log('图片加载完成，开始加载下一页数据');
      this.onLoadMore();
    }
  },
  
  onShow: function() {
    // 更新tabbar选中状态
    const currentPath = this.route;
    // 获取tabBar列表
    const tabBarList = app.globalData.tabBarState.list;
    
    // 首次显示标记
    if (!this._firstShowDone) {
      this._firstShowDone = true;
    }
    // 移除自动刷新逻辑，从其他页面后退到首页时不刷新
    
    if (tabBarList && tabBarList.length > 0) {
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
        if (typeof this.getTabBar === 'function' && this.getTabBar()) {
          this.getTabBar().setData({ selected: selectedIndex });
        }
      }
    }
  },

  // 点击搜索框跳转到搜索建议页面
  onSearchBoxTap() {
    wx.navigateTo({ url: '/pages/index/search-suggestion/search-suggestion' });
  },

  // 详情类型选择（活鲜、冰鲜、冻品、干货）
  onDetailTypeSelect(e) {
    const detailType = e.currentTarget.dataset.type;
    this.setData({ selectedDetailType: detailType });
    // 重新请求后端接口获取数据
    this.refreshHome();
  },

  // 产品类型选择（海水区、淡水区）
  onProductTypeSelect(e) {
    const productType = e.currentTarget.dataset.type;
    this.setData({ selectedProductType: productType });
    // 重新请求后端接口获取数据
    this.refreshHome();
  },

  // 首页刷新：重置页码并拿第一页
  refreshHome() {
    // 避免与正在加载冲突
    if (this.data.loading) return;
    this.setData({ currentPage: 1, hasMore: true });
    this.getProductsByStatus(1).catch(err => {
      console.error('加载商品失败:', err);
    });
  },

  // 计算分页与是否还有更多
  computePagination(body, list, page) {
    const pageSize = this.data.pageSize;
    const totalPagesFromBody = Number(body?.totalPages ?? body?.data?.totalPages ?? body?.data?.data?.totalPages ?? 0);
    const totalElements = Number(body?.totalElements ?? body?.data?.totalElements ?? body?.data?.data?.totalElements ?? 0);
    let totalPages = 0;
    if (totalPagesFromBody > 0) {
      totalPages = totalPagesFromBody;
    } else if (totalElements > 0 && pageSize > 0) {
      totalPages = Math.ceil(totalElements / pageSize);
    } else if (Array.isArray(list)) {
      // 无分页信息时，按是否达到页大小推断是否还有更多
      totalPages = list.length >= pageSize ? page + 1 : page;
    }
    const hasMore = totalPages > 0 ? page < totalPages : (Array.isArray(list) && list.length >= pageSize);
    return { totalPages, hasMore };
  },

  // 加载热售商品（公共列表）
  getProductsByStatus(page = 1) {
    return new Promise((resolve, reject) => {
      const isLoggedIn = app.globalData && app.globalData.isLogin === true;
      const accessToken = app.globalData?.roleData?.accessToken || '';
      
      this.setData({ loading: true });
      
      // 根据登录状态决定请求参数
      const requestConfig = {
        url: `${app.globalData.baseUrl || ''}/search/byType`,
        method: 'POST',
        data: {sortType:'orderbyprice', offset: this.data.pageSize*(page - 1), limit: this.data.pageSize, productType: this.data.selectedProductType, detailType: this.data.selectedDetailType },
        header: {
          'Content-Type': 'application/json'
        }
      };
      
      // 已登录状态添加Authorization头
      if (isLoggedIn && accessToken) {
        requestConfig.header.Authorization = `Bearer ${accessToken}`;
      }
      
      app.request(requestConfig).then(res => {
        const body = res && res.data ? res.data : {};
        // 兼容多种返回结构：data.data.content、data.content、data（数组）或直接数组
        const list = Array.isArray(body?.data?.data?.content)
          ? body.data.data.content
          : Array.isArray(body?.data?.content)
            ? body.data.content
            : Array.isArray(body?.content)
              ? body.content
              : Array.isArray(body?.data)
                ? body.data
                : Array.isArray(body)
                  ? body
                  : [];

        if (Array.isArray(list)) {
          const formatted = list.map(product => {
            // 统一提取图片URL，去除反引号/空格等干扰字符
            let imageUrl = product.imageUrl || product.mainImageUrl || product.mainImage || '';
            if (typeof imageUrl === 'string') {
              const match = imageUrl.match(/https?:\/\/[^`\s]+/);
              imageUrl = match ? match[0] : imageUrl.replace(/[`'\"]/g, '').trim();
            }
            return {
              id: String(product.id || ''),
              productName: product.productName || '',
              price: product.price || product.price2 || '0.00',
              salesVolume: product.salesVolume || product.sales || 0,
              mainImage: imageUrl,
              productType: product.productType || '',
              detailType: product.detailType || '',
              productStatus: product.productStatus || ''
            };
          });
          const merged = page === 1 ? formatted : [...(this.data.products || []), ...formatted];
          const { totalPages, hasMore } = this.computePagination(body, list, page);
          this.setData({
            products: merged,
            displayProducts: merged,
            currentPage: page,
            totalPages: totalPages,
            hasMore: hasMore,
            loading: false
          });
          resolve({ success: true, page, hasMore });
        } else {
          this.setData({ loading: false });
          wx.showToast({ title: '获取商品失败', icon: 'error' });
          resolve({ success: false, page });
        }
      }).catch(err => {
        this.setData({ loading: false });
        wx.showToast({ title: '网络错误', icon: 'error' });
        reject(err);
      });
    });
  },

  // 组件触发加载更多
  onLoadMore() {
    // 确保只有在图片加载完成后才允许请求更多数据
    if (this.data.loading || !this.data.hasMore || !this.data.imagesLoaded) return;
    const nextPage = this.data.currentPage + 1;
    this.getProductsByStatus(nextPage);
  },

  // 点击商品项，跳转详情
  onProductTap(e) {
    const productId = String(e.detail.productId);
    wx.navigateTo({ url: '/pages/sell/product-detail/index?productId=' + productId });
  },

  // 滚动到底部时触发加载更多
  onScrollToLower() {
    console.log('滚动到底部，触发加载更多');
    console.log('this.data.currentPage:',this.data.currentPage);
    // 确保只有在图片加载完成后才允许请求更多数据
    const canLoadMore = !this.data.loading && this.data.hasMore && this.data.imagesLoaded;
    if (canLoadMore) {
      this.onLoadMore();
    }
  }
})