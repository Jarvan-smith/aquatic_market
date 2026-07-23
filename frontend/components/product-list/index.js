const mediaRequest = require('../../utils/mediaRequest.js');
Component({
  /**
   * 组件的属性列表
   */
  properties: {
    // 商品列表数据
    products: {
      type: Array,
      value: [],
      observer(newVal) {
        this.processDisplayProducts(newVal);
      }
    },
    // 是否显示加载动画
    loading: {
      type: Boolean,
      value: false
    },
    // 是否还有更多数据
    hasMore: {
      type: Boolean,
      value: true
    },
    // 当前页码
    currentPage: {
      type: Number,
      value: 1
    },
    // 总页数
    totalPages: {
      type: Number,
      value: 0
    },
    // 商品管理模式下显示卡片底部操作按钮
    showManagementActions: {
      type: Boolean,
      value: false
    },
    // 首页显示优惠信息条
    showDealBar: {
      type: Boolean,
      value: false
    }
  },

  /**
   * 组件的初始数据
   */
  data: {
    // 内部状态
    displayProducts: [],
    // 跟踪已处理的商品ID，避免重复处理（使用数组存储）
    processedIds: [],
    // 图片加载完成状态
    imagesLoaded: false
  },

  /**
   * 组件的方法列表
   */
  methods: {
    /**
     * 商品点击事件
     */
    onProductClick(e) {
      const productId = e.currentTarget.dataset.id;
      this.triggerEvent('productclick', { productId });
    },

    // 切换主营规格（转发到父页面）
    onSwitchMainSpec(e) {
      const id = e.currentTarget.dataset.id;
      this.triggerEvent('switchmainspec', { id });
    },

    // 更改库存（转发到父页面）
    onUpdateInventory(e) {
      const id = e.currentTarget.dataset.id;
      this.triggerEvent('updateinventory', { id });
    },

    // 下架商品（转发到父页面）
    onOfflineProduct(e) {
      const id = e.currentTarget.dataset.id;
      this.triggerEvent('offlineproduct', { id });
    },

    // 删除商品（转发到父页面）
    onDeleteProduct(e) {
      const id = e.currentTarget.dataset.id;
      this.triggerEvent('deleteproduct', { id });
    },

    /**
     * 触底加载更多
     */
    onReachBottom() {
      if (!this.data.loading && this.data.hasMore) {
        this.triggerEvent('loadmore');
      }
    },

    /**
     * 预加载数据
     */
    preloadData(nextPage) {
      this.triggerEvent('preload', { page: nextPage });
    },

    // 使用 mediaRequest 处理商品主图
    processDisplayProducts(products) {
      const mediaRequest = require('../../utils/mediaRequest.js');
      const defaultImage = '../../assets/icons/default-product.png';
      if (!Array.isArray(products)) {
        this.setData({ displayProducts: [] });
        return;
      }
      
      // 获取已处理的商品ID数组
      const processedIds = this.data.processedIds || [];
      
      // 获取现有displayProducts，用于复用已处理的商品数据
      const existingDisplayProducts = this.data.displayProducts || [];
      const existingProductsMap = new Map();
      existingDisplayProducts.forEach(item => {
        if (item.id) {
          existingProductsMap.set(item.id, item);
        }
      });
      
      // 检查是否是全新的数据列表（比如切换分类或搜索）
      // 如果新数据列表的第一个商品ID不在已处理数组中，说明是全新列表
      const isNewList = products.length > 0 && !processedIds.includes(products[0].id);
      
      // 如果是全新列表，清空已处理数组和现有商品映射
      let updatedProcessedIds = isNewList ? [] : [...processedIds];
      
      // 为每个商品创建处理任务
      const tasks = products.map(product => {
        // 如果商品ID已处理，且在现有displayProducts中有数据，直接复用
        if (updatedProcessedIds.includes(product.id) && existingProductsMap.has(product.id)) {
          return Promise.resolve(existingProductsMap.get(product.id));
        }
        
        // 处理新增商品的图片
        const url = product.mainImage;
        if (typeof url === 'string' && url) {
          return mediaRequest.requestMediaResource(url)
            .then(tempPath => ({ ...product, displayImage: tempPath || url }))
            .catch(() => ({ ...product, displayImage: url || defaultImage }));
        }
        return Promise.resolve({ ...product, displayImage: defaultImage });
      });
      
      Promise.all(tasks)
        .then(processedProducts => {
          // 更新已处理商品ID数组
          processedProducts.forEach(item => {
            if (item.id && !updatedProcessedIds.includes(item.id)) {
              updatedProcessedIds.push(item.id);
            }
          });
          
          // 检查是否是当前页面加载（不是滚动加载更多）
          // 只有当产品列表长度等于当前页码乘以页大小时，才认为是第一屏加载
          // 或者当是第一页数据时（页码为1）
          const pageSize = 6; // 与首页pageSize保持一致
          const isFirstPage = products.length === pageSize;
          
          // 更新displayProducts、已处理ID列表和图片加载状态
          this.setData({
            displayProducts: processedProducts,
            processedIds: updatedProcessedIds,
            imagesLoaded: isFirstPage // 只有第一屏加载时才设置图片加载完成状态
          });
          
          // 如果是第一屏图片加载完成，通知父组件
          if (isFirstPage) {
            this.triggerEvent('imagesloaded', { loaded: true });
          }
        })
        .catch(() => {
          // 处理失败时，确保所有商品都有默认图片
          const fallbackProducts = products.map(item => ({
            ...item,
            displayImage: item.mainImage || defaultImage
          }));
          
          // 更新已处理商品ID数组
          fallbackProducts.forEach(item => {
            if (item.id && !updatedProcessedIds.includes(item.id)) {
              updatedProcessedIds.push(item.id);
            }
          });
          
          // 检查是否是当前页面加载（不是滚动加载更多）
          // 只有当产品列表长度等于当前页码乘以页大小时，才认为是第一屏加载
          // 或者当是第一页数据时（页码为1）
          const pageSize = 6; // 与首页pageSize保持一致
          const isFirstPage = products.length === pageSize;
          
          this.setData({
            displayProducts: fallbackProducts,
            processedIds: updatedProcessedIds,
            imagesLoaded: isFirstPage // 即使加载失败，也标记为已加载，避免阻塞后续操作
          });
          
          // 如果是第一屏图片加载完成，通知父组件
          if (isFirstPage) {
            this.triggerEvent('imagesloaded', { loaded: true });
          }
        });
    }
  },

  /**
   * 生命周期函数
   */
  lifetimes: {
    attached() {
      // 监听页面滚动，实现预加载
      const page = getCurrentPages().pop();
      // 保存原始 onPageScroll，方便在组件卸载时恢复
      this._originalOnPageScroll = page.onPageScroll;

      // 组件挂载时处理图片
      this.processDisplayProducts(this.data.products);
      
      const that = this;
      // 添加防抖定时器
      let scrollTimer = null;
      // 监听页面滚动，实现加载更多
      page.onPageScroll = function(e) {
        // 调用原始页面滚动处理（如果存在）
        if (that._originalOnPageScroll) {
          that._originalOnPageScroll.call(this, e);
        }
        
        // 防抖处理，避免频繁触发
        if (scrollTimer) {
          clearTimeout(scrollTimer);
        }
        scrollTimer = setTimeout(() => {
          // 简化版滚动处理，直接触发加载更多
          // 确保只有在图片加载完成后才触发
          const canLoadMore = !that.data.loading && that.data.hasMore && that.data.imagesLoaded;
          if (canLoadMore) {
            that.triggerEvent('loadmore');
          }
        }, 200); // 200ms防抖
      };

    },

    detached() {
      // 清理事件监听，恢复原始的 onPageScroll 方法
      const page = getCurrentPages().pop();
      if (page && this._originalOnPageScroll) {
        page.onPageScroll = this._originalOnPageScroll;
      }
    }
  }
});