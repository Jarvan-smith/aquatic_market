// 导入媒体请求工具
const mediaRequest = require('../../../utils/mediaRequest.js');

Page({
  data: {
    activeTab: 'hot', // 当前激活的标签
    products: [],      // 商品数据
    allProducts: [],   // 所有商品数据（用于过滤）
    app: null,
    // 分页相关状态
    currentPage: 1,
    totalPages: 0,
    loading: false,
    hasMore: true,
    pageSize: 6,       // 每页显示6个商品
    // 预加载缓存
    preloadedPages: {},
    // 子框架：主营规格切换结果
    showSwitchSpecPanel: false,
    switchSpecLoading: false,
    switchSpecError: '',
    switchSpecData: [],
    switchSpecProductId: '',
    // 初始化防抖：跳过首次 onShow
    skipNextOnShow: false,
    // 发布按钮显示：默认显示，运维隐藏
    showPublishButton: true,
    // 更改库存子框架：状态变量
    showUpdateInventoryPanel: false,
    updateInventoryLoading: false,
    updateInventoryError: '',
    updateInventoryData: [],
    updateInventoryProductId: ''
  },

  onLoad: function(options) {
    // 获取全局app实例
    const app = getApp();
    this.setData({
      app: app,
      // 首次加载后会立即触发 onShow，这里标记跳过
      skipNextOnShow: true
    });
    
    // 安全检查：确保roleData存在
    if (!app.globalData || !app.globalData.roleData) {
      console.error('角色数据不存在');
      wx.showToast({ title: '获取角色信息失败', icon: 'error' });
      return;
    }
    
    // 根据角色类型初始化加载
    const roleType = app.globalData.roleData.roleType || '';
    // 控制发布按钮显示：所有角色均显示
    this.setData({ showPublishButton: true });
    if (roleType === '运维') {
      // 运维人员默认选中"审核中"标签
      this.setData({
        activeTab: 'review'
      });
      // 请求审核中的商品数据
      this.getProductsByStatus('审核中');
    } else {
      // 非运维人员请求所有商品数据
      this.getProductsByRoleId();
    }
  },

  /**
   * 固定头部触摸事件处理，防止滚动穿透
   */
  onFixedHeaderTouchMove: function(e) {
    // 阻止事件冒泡和默认行为，防止下方滚动视图滚动
    return false;
  },

  onShow: function() {
    // 每次进入页面根据角色更新发布按钮显示
    const app = this.data.app || getApp();
    const roleType = app && app.globalData && app.globalData.roleData ? (app.globalData.roleData.roleType || '') : '';
    this.setData({ showPublishButton: true });
    
    // 返回上一页后自动触发，用于立即刷新列表
    // 跳过首次 onShow，避免与 onLoad 重复请求
    if (this.data.skipNextOnShow) {
      this.setData({ skipNextOnShow: false });
      return;
    }
    this.refreshProducts();
  },

  refreshProducts: function(force = false) {
    // 当需要强制刷新时忽略加载中的短路
    if (this.data.loading && !force) {
      return;
    }
    const app = this.data.app || getApp();
    if (!app || !app.globalData || !app.globalData.roleData) {
      return;
    }
    const roleType = app.globalData.roleData.roleType || '';
    const tab = this.data.activeTab;
    this.setData({ currentPage: 1 });
    if (roleType === '运维') {
      let status = '热售中';
      if (tab === 'editing') status = '修改中';
      else if (tab === 'review') status = '审核中';
      this.getProductsByStatus(status, 1);
    } else {
      this.getProductsByRoleId(1);
    }
  },

  // 根据状态获取商品数据（用于运维人员）
  getProductsByStatus: function(status, page = 1) {
    const app = this.data.app;
    const accessToken = app.globalData.roleData.accessToken;
    
    // 设置加载状态
    this.setData({
      loading: true
    });
    
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/listByStatus`,
      method: 'GET',
      data: {
        productStatus: status,
        page: page - 1,  // 后端通常从0开始
        size: this.data.pageSize // 每页5条
      },
      header: {
        'Authorization': `Bearer ${accessToken}`,
        'Content-Type': 'application/json'
      }
    }).then(res => {
      console.log('res.data.code:', res.data.code);
      if (res.data.code === 200 && res.data.data) {
        // 处理后端分页数据结构，数据在content字段中
        const dataArray = Array.isArray(res.data.data.content) ? res.data.data.content : (Array.isArray(res.data.data) ? res.data.data : []);
        
        // 计算总页数
        const totalElements = res.data.data.totalElements || 0;
        const totalPages = Math.ceil(totalElements / this.data.pageSize);
        
        // 数据格式转换：将后端返回的字段映射到前端需要的格式
        const formattedProducts = dataArray.map(product => {
          // 提取图片URL，处理格式不正确的情况
          let imageUrl = product.imageUrl || '';
          // 尝试从字符串中提取有效的URL
          if (imageUrl.includes('http')) {
            const urlMatch = imageUrl.match(/https?:\/\/[^`\s]+/);
            if (urlMatch) {
              imageUrl = urlMatch[0];
            }
          }
          
          // 转换为product-list组件需要的格式
          return {
            id: product.id,
            productName: product.productName || '',
            mainImage: imageUrl,
            price: product.price || 0,
            productStatus: product.productStatus || '',
            salesVolume: product.sales || 0,
            originalImageUrl: imageUrl, // 保存原始URL用于后续处理
            status: this.mapProductStatus(product.productStatus) // 保留原格式用于本地过滤
          };
        });
        
        // 更新分页信息
        this.setData({
          totalPages: totalPages,
          hasMore: page < totalPages
        });
        
        // 如果是第一页，则替换数据；否则追加数据
        if (page === 1) {
          this.loadProductImages(formattedProducts, true);
        } else {
          // 获取当前已加载的数据
          const currentProducts = this.data.products || [];
          this.loadProductImages([...currentProducts, ...formattedProducts], false);
        }
      } else {
        wx.showToast({ title: '获取商品失败', icon: 'error' });
        this.setData({ loading: false });
      }
    }).catch(err => {
      console.error('获取商品失败:', err);
      wx.showToast({ title: '网络错误', icon: 'error' });
      this.setData({ loading: false });
    });
  },

  // 根据角色ID获取所有商品数据（用于非运维人员）
  getProductsByRoleId: function(page = 1) {
    const app = this.data.app;
    const accessToken = app.globalData.roleData.accessToken;
    
    // 设置加载状态
    this.setData({
      loading: true
    });
    
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/listByRoleId`,
      method: 'GET',
      data: {
        page: page - 1,  // 后端通常从0开始
        size: 1000 // 每页5条
      },
      header: {
        'Authorization': `Bearer ${accessToken}`,
        'Content-Type': 'application/json'
      }
    }).then(res => {
      console.log('res.data.code:', res.data.code);
      if (res.data.code === 200 && res.data.data) {
        // 处理后端分页数据结构，数据在content字段中
        const dataArray = Array.isArray(res.data.data.content) ? res.data.data.content : (Array.isArray(res.data.data) ? res.data.data : []);
        
        // 计算总页数
        const totalElements = res.data.data.totalElements || 0;
        const totalPages = Math.ceil(totalElements / this.data.pageSize);
        
        // 数据格式转换：将后端返回的字段映射到前端需要的格式
        const formattedProducts = dataArray.map(product => {
          // 提取图片URL，处理格式不正确的情况
          let imageUrl = product.imageUrl || '';
          // 尝试从字符串中提取有效的URL
          if (imageUrl.includes('http')) {
            const urlMatch = imageUrl.match(/https?:\/\/[^`\s]+/);
            if (urlMatch) {
              imageUrl = urlMatch[0];
            }
          }
          
          // 转换为product-list组件需要的格式
          return {
            id: product.id,
            productName: product.productName || '',
            mainImage: imageUrl,
            price: product.price || 0,
            productStatus: product.productStatus || '',
            salesVolume: product.sales || 0,
            originalImageUrl: imageUrl, // 保存原始URL用于后续处理
            status: this.mapProductStatus(product.productStatus) // 保留原格式用于本地过滤
          };
        });
        
        // 更新分页信息
        this.setData({
          totalPages: totalPages,
          hasMore: page < totalPages
        });
        
        // 如果是第一页，则替换数据；否则追加数据
        if (page === 1) {
          this.loadProductImages(formattedProducts, true);
        } else {
          // 获取当前已加载的数据
          const currentProducts = this.data.products || [];
          this.loadProductImages([...currentProducts, ...formattedProducts], false);
        }
      } else {
        wx.showToast({ title: '获取商品失败', icon: 'error' });
        this.setData({ loading: false });
      }
    }).catch(err => {
      console.error('获取商品失败:', err);
      wx.showToast({ title: '网络错误', icon: 'error' });
      this.setData({ loading: false });
    });
  },
  
  // 将后端商品状态映射到前端状态标识
  mapProductStatus: function(status) {
    if (status === '热售中') return 'hot';
    else if (status === '修改中') return 'editing';
    else if (status === '审核中') return 'review';
    return 'hot'; // 默认状态
  },

  // 切换标签
  switchTab: function(e) {
    const tab = e.currentTarget.dataset.tab;
    this.setData({
      activeTab: tab
    });
    
    const app = this.data.app;
    // 安全检查：确保roleData存在
    if (!app || !app.globalData || !app.globalData.roleData) {
      console.error('角色数据不存在');
      wx.showToast({ title: '获取角色信息失败', icon: 'error' });
      return;
    }
    
    // 只有运维人员才需要根据标签切换商品数据
    const roleType = app.globalData.roleData.roleType || '';
    if (roleType === '运维') {
      // 将tab转换为对应的状态名称
      let status = '热售中';
      if (tab === 'editing') status = '修改中';
      else if (tab === 'review') status = '审核中';
      
      // 请求对应状态的商品数据
      this.getProductsByStatus(status);
    } else {
      // 非运维人员根据标签筛选本地数据
      this.filterProductsByTab(tab);
    }
  },

  // 根据标签筛选商品（用于非运维人员）
  filterProductsByTab: function(tab) {
    const allProducts = this.data.allProducts || [];
    let filteredProducts = [];
    
    if (tab === 'hot') {
      filteredProducts = allProducts.filter(product => product.status === 'hot');
    } else if (tab === 'editing') {
      filteredProducts = allProducts.filter(product => product.status === 'editing');
    } else if (tab === 'review') {
      filteredProducts = allProducts.filter(product => product.status === 'review');
    }
    
    // 重置分页状态
    this.setData({
      products: filteredProducts,
      currentPage: 1,
      hasMore: false // 本地过滤时不分页
    });
  },

  // 显示排序选项
  showSortOptions: function() {
    wx.showModal({
      title: '排序方式',
      content: '最近更新在上\n销量从高到低\n价格从高到低\n价格从低到高',
      showCancel: false
    });
  },

  // 切换主营规格
  switchMainSpec: function(e) {
    const id = e.detail && e.detail.id ? e.detail.id : e.currentTarget.dataset.id;
    const products = this.data.products;
    const product = products.find(p => p.id === id);
    
    // 检查商品状态，只有状态为"热售中"的商品才能切换主营规格
    if (!product || product.status !== 'hot') {
      wx.showToast({
        title: '只有热售中商品才可切换主营规格',
        icon: 'none'
      });
      return;
    }
    
    wx.showModal({
      title: '切换主营规格',
      content: '每24小时只能切换1次，是否切换？',
      success: (res) => {
        if (res.confirm) {
          const app = this.data.app || getApp();
          this.setData({
            showSwitchSpecPanel: true,
            switchSpecLoading: true,
            switchSpecError: '',
            switchSpecData: [],
            switchSpecProductId: String(id)
          });
          
          app.request({
            url: `${app.globalData.baseUrl || ''}/product/getSpecifications`,
            method: 'POST',
            data: { productId: String(id) },
          }).then(resp => {
            if (resp && resp.statusCode === 200 && resp.data && resp.data.specifications) {
              const specs = resp.data.specifications || [];
              // 使用媒体请求工具处理规格图片
              const tasks = specs.map(item => {
                const url = item.imageUrl || '';
                return mediaRequest.requestMediaResource(url)
                  .then(temp => ({ ...item, imageUrl: temp || url }))
                  .catch(() => ({ ...item, imageUrl: url }));
              });
              Promise.all(tasks)
                .then(updated => {
                  // 为每个规格构建 displayPairs（排除 id、imageUrl、price、price1、inventory、default，过滤空值），并限制总展示字段不超过10个
                  const enhanced = updated.map(it => {
                    const exclude = new Set(['id', 'imageUrl', 'price', 'price1', 'inventory', 'default']);
                    const hasValue = (v) => (v === 0 || v === '0' || (v !== null && v !== undefined && String(v).trim() !== ''));
                    const normalize = (v) => {
                      if (Array.isArray(v)) {
                        v = v.filter(x => x !== null && x !== undefined && String(x).trim() !== '').join('，');
                      } else if (typeof v === 'object' && v !== null) {
                        try { v = JSON.stringify(v); } catch (_) { v = String(v); }
                      }
                      v = String(v);
                      return v.replace(/^[\s+\-]+|[\s+\-]+$/g, '').trim();
                    };
                    const cleanKey = (k) => String(k).replace(/^[\s+\-]+|[\s+\-]+$/g, '').trim();
                    let pairs = Object.keys(it)
                      .filter(k => !exclude.has(k))
                      .map(k => ({ key: cleanKey(k), value: normalize(it[k]) }))
                      .filter(p => hasValue(p.value));
                    // 提取产地/运输，单独展示
                    const originPair = pairs.find(p => p.key === '产地');
                    const transportPair = pairs.find(p => p.key === '运输');
                    const origin = originPair ? originPair.value : '';
                    const transport = transportPair ? transportPair.value : '';
                    pairs = pairs.filter(p => p.key !== '产地' && p.key !== '运输');
                    const coreCount = ['price', 'price1', 'inventory']
                      .filter(k => hasValue(it[k])).length;
                    const maxExtras = Math.max(0, 10 - coreCount);
                    const limited = pairs.slice(0, maxExtras);
                    const first2 = limited.slice(0, 2);
                    const rest = limited.slice(2);
                    return { ...it, hasInventory: hasValue(it.inventory), origin, transport, displayPairs: limited, displayPairsFirst2: first2, displayPairsRest: rest };
                  });
                  this.setData({
                    switchSpecData: enhanced,
                    switchSpecLoading: false
                  });
                })
                .catch(() => {
                  // 即使图片处理失败，也展示数据（同样限制总展示字段不超过10个）
                  const enhanced = specs.map(it => {
                    const exclude = new Set(['id', 'imageUrl', 'price', 'price1', 'inventory', 'default']);
                    const hasValue = (v) => (v === 0 || v === '0' || (v !== null && v !== undefined && String(v).trim() !== ''));
                    const normalize = (v) => {
                      if (Array.isArray(v)) {
                        v = v.filter(x => x !== null && x !== undefined && String(x).trim() !== '').join('，');
                      } else if (typeof v === 'object' && v !== null) {
                        try { v = JSON.stringify(v); } catch (_) { v = String(v); }
                      }
                      v = String(v);
                      return v.replace(/^[\s+\-]+|[\s+\-]+$/g, '').trim();
                    };
                    const cleanKey = (k) => String(k).replace(/^[\s+\-]+|[\s+\-]+$/g, '').trim();
                    const pairs = Object.keys(it)
                      .filter(k => !exclude.has(k))
                      .map(k => ({ key: cleanKey(k), value: normalize(it[k]) }))
                      .filter(p => hasValue(p.value));
                    const originPair = pairs.find(p => p.key === '产地');
                    const transportPair = pairs.find(p => p.key === '运输');
                    const origin = originPair ? originPair.value : '';
                    const transport = transportPair ? transportPair.value : '';
                    pairs = pairs.filter(p => p.key !== '产地' && p.key !== '运输');
                    const coreCount = ['price', 'price1', 'inventory']
                      .filter(k => hasValue(it[k])).length;
                    const maxExtras = Math.max(0, 10 - coreCount);
                    const limited = pairs.slice(0, maxExtras);
                    const first2 = limited.slice(0, 2);
                    const rest = limited.slice(2);
                    return { ...it, hasInventory: hasValue(it.inventory), origin, transport, displayPairs: limited, displayPairsFirst2: first2, displayPairsRest: rest };
                  });
                  this.setData({
                    switchSpecData: enhanced,
                    switchSpecLoading: false
                  });
                });
            } else {
              const errMsg = (resp && resp.data && resp.data.error) ? resp.data.error : '切换失败';
              this.setData({
                switchSpecError: errMsg,
                switchSpecLoading: false
              });
              wx.showToast({ title: errMsg, icon: 'error' });
            }
          }).catch(error => {
            const errMsg = (error && error.data && error.data.error) ? error.data.error : '网络错误';
            this.setData({
              switchSpecError: errMsg,
              switchSpecLoading: false
            });
            wx.showToast({ title: errMsg, icon: 'error' });
          });
        }
      }
    });
  },

  // 设为主营规格（单选滑块）
  onSwitchDefault: function(e) {
    const index = e.currentTarget.dataset.index;
    let specs = [...(this.data.switchSpecData || [])];
    specs = specs.map((item, i) => ({ ...item, default: i === index }));
    this.setData({ switchSpecData: specs });
  },

  // 提交设为主营（调用后端接口）
  onSubmitDefaultSpec: function(e) {
    const specs = this.data.switchSpecData || [];
    const selected = specs.find(s => !!s.default);
    const specificationId = selected && selected.id;

    if (!specificationId) {
      wx.showToast({ title: '请先选择设为主营的规格', icon: 'error' });
      return;
    }

    const app = this.data.app || getApp();
    if (!app || !app.globalData || !app.globalData.roleData) {
      wx.showToast({ title: '获取角色信息失败', icon: 'error' });
      return;
    }

    wx.showLoading({ title: '提交中' });

    app.request({
      url: `${app.globalData.baseUrl || ''}/product/submitDefaulSpecification`,
      method: 'POST',
      data: { specificationId: String(specificationId) },
      header: {
        'Authorization': `Bearer ${app.globalData.roleData.accessToken}`,
        'Content-Type': 'application/json'
      }
    }).then(res => {
      const ok = !!(res && res.data && res.data.code === 200);
      if (ok) {
        wx.showToast({ title: '提交成功', icon: 'success' });
        const updated = specs.map(s => ({ ...s, default: String(s.id) === String(specificationId) }));
        this.setData({ switchSpecData: updated });
      } else {
        const msg = (res && res.data && res.data.error) ? res.data.error : '提交失败';
        wx.showToast({ title: msg, icon: 'error' });
      }
    }).catch(err => {
      const msg = (err && err.data && err.data.error) ? err.data.error : '提交失败';
      wx.showToast({ title: msg, icon: 'error' });
    }).finally(() => {
      wx.hideLoading();
    });
  },

  // 图片预览（子框架规格图片）
  onPreviewSpecImage: function(e) {
    const rawIndex = Number(e.currentTarget.dataset.index) || 0;
    const app = this.data.app || getApp();
    const cache = (app && app.globalData && app.globalData.tempMedia) ? app.globalData.tempMedia : {};
    const specs = this.data.switchSpecData || [];

    // 根据点击项，仅构建当前图片地址：优先使用缓存的 wxfile:// 临时路径，其次使用界面显示地址
    const pickUrl = (item) => {
      const raw = (item && (item.imageUrl || item.originalImageUrl || '')) || '';
      const cached = raw ? cache[raw] : '';
      if (cached && /^wxfile:\/\//.test(cached)) return cached;
      return raw;
    };

    if (!specs.length) {
      wx.showToast({ title: '暂无图片可预览', icon: 'none' });
      return;
    }

    const targetItem = specs[rawIndex] || specs[0];
    const current = pickUrl(targetItem);

    if (!current) {
      wx.showToast({ title: '图片不可用', icon: 'none' });
      return;
    }

    // 预览前快速校验，避免持续加载：若能获取图片信息则预览，否则提示不可用
    wx.getImageInfo({
      src: current,
      success: () => {
        wx.previewImage({
          current,
          urls: [current], // 仅预览当前一张
          showmenu: true
        });
      },
      fail: () => {
        wx.showToast({ title: '图片不可用', icon: 'none' });
      }
    });
  },

  // 关闭子框架
  closeSwitchSpecPanel: function() {
    console.log('关闭子框架');
    this.setData({
      showSwitchSpecPanel: false,
      switchSpecLoading: false,
      switchSpecError: '',
      switchSpecData: [],
      switchSpecProductId: ''
    });
    // 延迟触发以确保面板关闭后的状态已同步
    setTimeout(() => {
      this.refreshProducts(true);
    }, 100);
  },

  // 更改库存：进入与现有子框架完全一致的面板
  updateInventory: function(e) {
    const id = e.detail && (e.detail.productId || e.detail.id) ? (e.detail.productId || e.detail.id) : e.currentTarget.dataset.id;
    const products = this.data.products || [];
    const product = products.find(p => String(p.id) === String(id));
    // 同主营规格：仅热售中商品允许更改库存
    if (!product || product.status !== 'hot') {
      wx.showToast({ title: '只有热售中商品才可更改库存', icon: 'none' });
      return;
    }
    const app = this.data.app || getApp();
    this.setData({
      showUpdateInventoryPanel: true,
      updateInventoryLoading: true,
      updateInventoryError: '',
      updateInventoryData: [],
      updateInventoryProductId: String(id)
    });
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/getSpecifications`,
      method: 'POST',
      data: { productId: String(id) },
    }).then(resp => {
      if (resp && resp.statusCode === 200 && resp.data && resp.data.specifications) {
        const specs = resp.data.specifications || [];
        const tasks = specs.map(item => {
          const url = item.imageUrl || '';
          return mediaRequest.requestMediaResource(url)
            .then(temp => ({ ...item, imageUrl: temp || url }))
            .catch(() => ({ ...item, imageUrl: url }));
        });
        Promise.all(tasks)
          .then(updated => {
            const exclude = new Set(['id', 'imageUrl', 'price', 'price1', 'inventory', 'default']);
            const hasValue = (v) => (v === 0 || v === '0' || (v !== null && v !== undefined && String(v).trim() !== ''));
            const normalize = (v) => {
              if (Array.isArray(v)) {
                v = v.filter(x => x !== null && x !== undefined && String(x).trim() !== '').join('，');
              } else if (typeof v === 'object' && v !== null) {
                try { v = JSON.stringify(v); } catch (_) { v = String(v); }
              }
              v = String(v);
              return v.replace(/^[\s+\-]+|[\s+\-]+$/g, '').trim();
            };
            const cleanKey = (k) => String(k).replace(/^[\s+\-]+|[\s+\-]+$/g, '').trim();
            const enhanced = updated.map(it => {
              const pairs = Object.keys(it)
                .filter(k => !exclude.has(k))
                .map(k => ({ key: cleanKey(k), value: normalize(it[k]) }))
                .filter(p => hasValue(p.value));
              const coreCount = ['price', 'price1', 'inventory']
                .filter(k => hasValue(it[k])).length;
              const maxExtras = Math.max(0, 10 - coreCount);
              const limited = pairs.slice(0, maxExtras);
              const first2 = limited.slice(0, 2);
              const rest = limited.slice(2);
              return { ...it, hasInventory: hasValue(it.inventory), displayPairs: limited, displayPairsFirst2: first2, displayPairsRest: rest };
            });
            this.setData({ updateInventoryData: enhanced, updateInventoryLoading: false });
          })
          .catch(() => {
            this.setData({ updateInventoryData: specs, updateInventoryLoading: false });
          });
      } else {
        const errMsg = (resp && resp.data && resp.data.error) ? resp.data.error : '加载失败';
        this.setData({ updateInventoryError: errMsg, updateInventoryLoading: false });
        wx.showToast({ title: errMsg, icon: 'error' });
      }
    }).catch(error => {
      const errMsg = (error && error.data && error.data.error) ? error.data.error : '网络错误';
      this.setData({ updateInventoryError: errMsg, updateInventoryLoading: false });
      wx.showToast({ title: errMsg, icon: 'error' });
    });
  },

  // 图片预览（更改库存子框架）
  onPreviewInventoryImage: function(e) {
    const rawIndex = Number(e.currentTarget.dataset.index) || 0;
    const app = this.data.app || getApp();
    const cache = (app && app.globalData && app.globalData.tempMedia) ? app.globalData.tempMedia : {};
    const specs = this.data.updateInventoryData || [];
    const pickUrl = (item) => {
      const raw = (item && (item.imageUrl || item.originalImageUrl || '')) || '';
      const cached = raw ? cache[raw] : '';
      if (cached && /^wxfile:\/\//.test(cached)) return cached;
      return raw;
    };
    if (!specs.length) {
      wx.showToast({ title: '暂无图片可预览', icon: 'none' });
      return;
    }
    const targetItem = specs[rawIndex] || specs[0];
    const current = pickUrl(targetItem);
    if (!current) {
      wx.showToast({ title: '图片不可用', icon: 'none' });
      return;
    }
    wx.getImageInfo({
      src: current,
      success: () => {
        wx.previewImage({ current, urls: [current], showmenu: true });
      },
      fail: () => { wx.showToast({ title: '图片不可用', icon: 'none' }); }
    });
  },

  // 关闭更改库存子框架
  closeUpdateInventoryPanel: function() {
    this.setData({
      showUpdateInventoryPanel: false,
      updateInventoryLoading: false,
      updateInventoryError: '',
      updateInventoryData: [],
      updateInventoryProductId: ''
    });
    setTimeout(() => { this.refreshProducts(true); }, 100);
  },

  // 切换默认（更改库存子框架中的同结构控件）
  onSwitchInventoryDefault: function(e) {
    const idx = Number(e.currentTarget.dataset.index) || 0;
    const list = (this.data.updateInventoryData || []).map((it, i) => ({ ...it, default: i === idx }));
    this.setData({ updateInventoryData: list });
  },

  // 库存输入（更改库存子框架）
  onInventoryInput: function(e) {
    const idx = Number(e.currentTarget.dataset.index) || 0;
    let val = e.detail.value;
    val = String(val || '').replace(/[^\d]/g, '');
    const num = val === '' ? 0 : parseInt(val, 10);
    const list = (this.data.updateInventoryData || []).slice();
    if (!list[idx]) return;
    list[idx].inventory = num;
    this.setData({ updateInventoryData: list });
  },

  // 提交（更改库存子框架：结构一致，功能占位）
  onSubmitInventory: function() {
    const app = getApp();
    const specs = this.data.updateInventoryData || [];
    if (!specs.length) {
      wx.showToast({ title: '无可提交规格', icon: 'none' });
      return;
    }
    // 构造提交数据：specId -> inventory
    const inventorys = {};
    for (let i = 0; i < specs.length; i++) {
      const spec = specs[i];
      const sid = Number(spec.id || spec.specificationId || 0);
      const inv = Number(spec.inventory || 0);
      if (!sid || sid <= 0) continue;
      if (inv < 0 || !Number.isFinite(inv)) {
        wx.showToast({ title: '库存需为非负整数', icon: 'none' });
        return;
      }
      inventorys[sid] = Math.floor(inv);
    }
    if (Object.keys(inventorys).length === 0) {
      wx.showToast({ title: '无有效规格可提交', icon: 'none' });
      return;
    }
+   // 提交时打印 inventorys
+   console.log('提交更改库存 payload inventorys:', inventorys);
    wx.showLoading({ title: '提交中' });
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/changeInventory`,
      method: 'POST',
      data: { inventorys }
    }).then((resp) => {
      if (resp && resp.data && resp.data.code === 200) {
        wx.showToast({ title: '库存更新成功', icon: 'success' });
        this.closeUpdateInventoryPanel();
      } else {
        const msg = (resp && resp.data && resp.data.error) ? resp.data.error : '更新失败';
        wx.showToast({ title: msg, icon: 'error' });
      }
    }).catch((err) => {
      if (err && err.statusCode === 400 && err.data && err.data.code === 200) {
        wx.showToast({ title: '库存更新成功', icon: 'success' });
        this.closeUpdateInventoryPanel();
      } else {
        const msg = (err && err.data && err.data.error) ? err.data.error : '网络或服务器错误';
        wx.showToast({ title: msg, icon: 'error' });
      }
    }).finally(() => {
      wx.hideLoading();
    });
  },

  // 下架商品
  offlineProduct: function(e) {
    const id = e.detail && e.detail.id ? e.detail.id : e.currentTarget.dataset.id;
    const app = getApp();
    if (!app || !app.globalData || !app.globalData.roleData) {
      wx.showToast({ title: '未登录或角色信息缺失', icon: 'error' });
      return;
    }
    const accessToken = app.globalData.roleData.accessToken;

    wx.showModal({
      title: '下架商品',
      content: '确定要下架此商品吗？',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '下架中' });
          // 调用后端下架接口
          app.request({
            url: `${app.globalData.baseUrl || ''}/product/unpublish`,
            method: 'POST',
            data: { productId: String(id) },
            header: {
              'Authorization': `Bearer ${accessToken}`,
              'Content-Type': 'application/json'
            }
          }).then((resp) => {
            // 优先按应用码判断
            if (resp && resp.data && resp.data.code === 200) {
              wx.showToast({ title: '下架成功', icon: 'success' });
              this.updateProductStatus(id, 'editing');
              // 刷新列表，确保分页与数据一致
              this.refreshProducts(true);
            } else {
              wx.showToast({ title: '下架失败', icon: 'error' });
            }
          }).catch((err) => {
            // 某些接口可能使用HTTP 400但body内code=200表示成功
            if (err && err.statusCode === 400 && err.data && err.data.code === 200) {
              wx.showToast({ title: '下架成功', icon: 'success' });
              this.updateProductStatus(id, 'editing');
              this.refreshProducts(true);
            } else {
              const msg = (err && err.data && err.data.error) ? err.data.error : '网络或服务器错误';
              wx.showToast({ title: msg, icon: 'error' });
            }
          }).finally(() => {
            wx.hideLoading();
          });
        }
      }
    });
  },

  // 删除商品
  deleteProduct: function(e) {
    const id = e.detail && e.detail.id ? e.detail.id : e.currentTarget.dataset.id;
    const app = getApp();
    if (!app || !app.globalData || !app.globalData.roleData) {
      wx.showToast({ title: '未登录或角色信息缺失', icon: 'error' });
      return;
    }
    const accessToken = app.globalData.roleData.accessToken;

    // 第一次确认
    wx.showModal({
      title: '删除商品',
      content: '确定删除此产品吗？',
      success: (first) => {
        if (first.confirm) {
          // 二次确认
          wx.showModal({
            title: '再次确认',
            content: '将进行删除操作，是否继续？',
            success: (second) => {
              if (second.confirm) {
                wx.showLoading({ title: '删除中' });
                app.request({
                  url: `${app.globalData.baseUrl || ''}/product/delete`,
                  method: 'POST',
                  data: { productId: String(id) },
                  header: {
                    'Authorization': `Bearer ${accessToken}`,
                    'Content-Type': 'application/json'
                  }
                }).then((resp) => {
                  if (resp && resp.data && resp.data.code === 200) {
                    wx.showToast({ title: '删除成功', icon: 'success' });
                    // 移除本地列表中的该商品并刷新
                    const products = (this.data.products || []).filter(p => p.id !== id);
                    this.setData({ products });
                    this.refreshProducts(true);
                  } else {
                    wx.showToast({ title: '删除失败', icon: 'error' });
                  }
                }).catch((err) => {
                  if (err && err.statusCode === 400 && err.data && err.data.code === 200) {
                    wx.showToast({ title: '删除成功', icon: 'success' });
                    const products = (this.data.products || []).filter(p => p.id !== id);
                    this.setData({ products });
                    this.refreshProducts(true);
                  } else {
                    const msg = (err && err.data && err.data.error) ? err.data.error : '网络或服务器错误';
                    wx.showToast({ title: msg, icon: 'error' });
                  }
                }).finally(() => {
                  wx.hideLoading();
                });
              }
            }
          });
        }
      }
    });
  },

  // 更新商品状态
  updateProductStatus: function(id, newStatus) {
    const products = this.data.products;
    const index = products.findIndex(p => p.id === id);
    if (index !== -1) {
      products[index].status = newStatus;
      this.setData({
        products: products
      });
    }
  },

  // 发布商品
  publishProduct: function() {
    wx.navigateTo({
      url: '/pages/sell/product-edit/index'
    });
  },

  // 点击商品项
  onProductTap: function(e) {
    // 从组件事件中获取商品ID
    const productId = e.detail.productId;
    const app = getApp();
    console.log('商品管理页面获取全局app实例');
    // 安全检查：确保roleData存在
    if (!app || !app.globalData || !app.globalData.roleData) {
      console.error('角色数据不存在');
      return;
    }
    
    const roleType = app.globalData.roleData.roleType || '';
    const activeTab = this.data.activeTab;
    
    console.log('角色类型:', roleType, '当前标签:', activeTab);

    // 所有用户在“热售中”标签点击商品，跳转到商品详情页
    if (activeTab === 'hot') {
      const stringProductId = String(productId);
      const navigateUrl = '/pages/sell/product-detail/index?productId=' + stringProductId;
      console.warn('准备跳转到商品详情页:', navigateUrl);
      wx.navigateTo({
        url: navigateUrl,
        success: function(res) {
          console.warn('=== 跳转商品详情成功 ===', res);
        },
        fail: function(err) {
          console.error('=== 跳转商品详情失败 ===', err);
          console.error('错误详情:', JSON.stringify(err));
        },
        complete: function() {
          console.log('跳转商品详情操作完成');
        }
      });
      return;
    }

    // 在“修改中”标签点击商品，跳转到商品编辑页面
    if (activeTab === 'editing') {
      const stringProductId = String(productId);
      const navigateUrl = '/pages/sell/product-modify/index?productId=' + stringProductId;
      console.warn('准备跳转到商品修改页面（修改中）:', navigateUrl);
      wx.navigateTo({
        url: navigateUrl,
        success: function(res) {
          console.warn('=== 跳转商品修改成功 ===', res);
        },
        fail: function(err) {
          console.error('=== 跳转商品修改失败 ===', err);
          console.error('错误详情:', JSON.stringify(err));
        },
        complete: function() {
          console.log('跳转商品修改操作完成');
        }
      });
      return;
    }

    // 只有当角色为"运维"且当前标签为"审核中"时，才跳转到编辑页面
    if (roleType === '运维' && activeTab === 'review') {
      console.log('满足跳转条件，准备跳转到商品编辑页面，productId:', productId);
      // 确保productId是字符串类型
      const stringProductId = String(productId);
      const navigateUrl = '/pages/sell/product-edit/index?productId=' + stringProductId;
      console.warn('准备跳转到:', navigateUrl);
      
      wx.navigateTo({
        url: navigateUrl,
        success: function(res) {
          console.warn('=== 跳转成功 ===', res);
        },
        fail: function(err) {
          console.error('=== 跳转失败 ===', err);
          console.error('错误详情:', JSON.stringify(err));
        },
        complete: function() {
          console.log('跳转操作完成');
        }
      });
    }
  },

  // 使用媒体工具加载主图（保持不变）
  loadProductImages: function(products, isFirstPage = true) {
    const tasks = products.map(product => {
      const url = product.originalImageUrl || product.mainImage || '';
      return mediaRequest.requestMediaResource(url)
        .then(tempPath => ({ ...product, mainImage: tempPath || url }))
        .catch(() => ({ ...product, mainImage: url }));
    });
    
    Promise.all(tasks)
      .then(updatedProducts => {
        const app = this.data.app || getApp();
        const roleType = app.globalData.roleData.roleType || '';
        const activeTab = this.data.activeTab;
        const displayProducts = roleType !== '运维'
          ? updatedProducts.filter(product => product.status === activeTab)
          : updatedProducts;
        
        // 更新数据
        this.setData({
          products: displayProducts,
          allProducts: isFirstPage ? updatedProducts : this.data.allProducts,
          loading: false
        });
        
        // 打印已加载的商品个数
        console.log('已加载的商品个数:', displayProducts.length);
      })
      .catch(error => {
        console.error('加载媒体资源失败:', error);
        // 即使图片加载失败，也显示商品列表，只是图片可能无法正常显示
        const app = this.data.app || getApp();
        const roleType = app.globalData.roleData.roleType || '';
        const activeTab = this.data.activeTab;
        const displayProducts = roleType !== '运维'
          ? products.filter(product => product.status === activeTab)
          : products;
        this.setData({
          products: displayProducts,
          allProducts: isFirstPage ? products : this.data.allProducts,
          loading: false
        });
      });
  },

  // 返回上一页
  navigateBack: function() {
    wx.navigateBack();
  },
  
  // 加载更多商品
  onLoadMore: function() {
    const app = this.data.app;
    if (!app || !app.globalData || !app.globalData.roleData) {
      return;
    }
    
    const roleType = app.globalData.roleData.roleType || '';
    const nextPage = this.data.currentPage + 1;
    
    this.setData({
      currentPage: nextPage
    });
    
    if (roleType === '运维') {
      // 运维人员根据状态加载更多
      let status = '热售中';
      if (this.data.activeTab === 'editing') status = '修改中';
      else if (this.data.activeTab === 'review') status = '审核中';
      
      this.getProductsByStatus(status, nextPage);
    } else {
      // 非运维人员加载更多
      this.getProductsByRoleId(nextPage);
    }
  },
  
  // 预加载数据
  onPreloadData: function(e) {
    const page = e.detail.page;
    const { preloadedPages, totalPages } = this.data;
    
    // 只做预加载页号标记，不发起网络请求，避免与正式加载重复
    if (!preloadedPages[page] && page <= totalPages) {
      const newPreloadedPages = { ...preloadedPages };
      newPreloadedPages[page] = true;
      this.setData({ preloadedPages: newPreloadedPages });
    }
  },
  
  // 监听页面滚动
  onPageScroll: function(e) {
    // 此方法将由product-list组件接管
  }
});







//