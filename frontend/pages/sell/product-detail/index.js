const app = getApp();
const mediaRequest = require('../../../utils/mediaRequest.js');
const { previewImageSingle } = require('../../../utils/preview.js');
// 商品详情页面
Page({
  data: {
    // 从编辑页面接收的数据
    productName: '',
    productType: '',
    detailType: '',
    middle_lab: {},
    middleLabArray: [],
    specifications: [],
    afterSalesDays: 0,
    detailImages: {},
    // 当前显示的图片key
    currentImageKey: 0,
    // 图片总数
    totalImages: 0,
    // 当前已加载的图片索引
    loadedImageIndex: 0,
    videoUrl: '',
    description: '',
    // 存储用户选择的规格值
    selectedValues: {},
    // 当前显示的价格
    currentPrice: '0.00',
    // 原价
    price1: '0.00',
    // 视频悬浮窗位置，起始位置在轮播图右侧
    videoPosition: {
      left: 0,
      top: 0
    },
    changed: false,
    create: false,
    videoChanged: false,
    // 购买数量，默认1，最大1000
    quantity: 1,
    // 地址相关
    defaultAddress: null,
    addressList: [],
    // 支付子框架相关数据
    showPaymentModal: false,
    orderProductImage: '',
    selectedSpecifications: '',
    selectedPaymentMethod: 'wechat', // 默认微信支付
    orderAmount: 0,
    orderId: '',
  },

  // 获取地址列表并设置默认地址
  getAddressList: function() {
    return app.request({
      url: `${app.globalData.baseUrl || ''}/role/accessAddressList`,
      method: 'POST',
      data: {}
    }).then(res => {
      console.log('地址列表响应:', res);
      
      if (res && res.data && res.data.data && Array.isArray(res.data.data)) {
        // 筛选出收货地址
        const receivingAddresses = res.data.data.filter(addr => addr.isReceivingAddress === true);
        
        // 找出默认地址
        const defaultAddress = receivingAddresses.find(addr => addr.isDefault === true) || receivingAddresses[0] || null;
        
        this.setData({
          addressList: receivingAddresses,
          defaultAddress: defaultAddress,
          address: defaultAddress // 同时设置address变量，确保页面正确显示
        });
        
        // 同步更新全局的defaultAddressId
        if (defaultAddress && defaultAddress.id) {
          app.globalData.defaultAddressId = defaultAddress.id;
          console.log('已更新全局defaultAddressId:', defaultAddress.id);
        }
        
        console.log('默认地址:', defaultAddress);
      }
      
      return res;
    }).catch(err => {
      console.error('获取地址列表失败:', err);
      return Promise.reject(err);
    });
  },
  
  onLoad: function(options) {
    console.log('product-detail onLoad options:', options);
    // 监听来自地址库页面的事件
    const eventChannel = this.getOpenerEventChannel();
    if (eventChannel) {
      eventChannel.on('selectAddress', function(data) {
        if (data.address) {
          // 更新页面上的地址信息
          this.setData({
            address: data.address,
            defaultAddress: data.address // 同时更新defaultAddress
          });
          console.log('通过事件通道更新地址:', data.address);
        }
      }.bind(this));
    }
    
    // 解码productDetailSnapshotId，处理URL编码问题
    const decodeProductDetailSnapshotId = (encodedId) => {
      if (!encodedId) return '';
      try {
        return decodeURIComponent(encodedId);
      } catch (e) {
        console.warn('解码productDetailSnapshotId失败，使用原始值:', encodedId);
        return encodedId;
      }
    };
    
    // 获取解码后的productDetailSnapshotId
    const decodedSnapshotId = decodeProductDetailSnapshotId(options.productDetailSnapshotId);
    
    console.log('解码前的productDetailSnapshotId:', options.productDetailSnapshotId);
    console.log('解码后的productDetailSnapshotId:', decodedSnapshotId);
    
    // 检查是否有productId参数
    const hasProductId = options.productId ? true : false;
    
    // 将hasProductId保存到data中，确保使用解码后的productDetailSnapshotId
    this.setData({
      hasProductId: hasProductId,
      // 保存解码后的productDetailSnapshotId参数
      productDetailSnapshotId: decodedSnapshotId
    });
    
    // 获取地址列表
    this.getAddressList();
    
    // 根据预览标记设置changed，用于控制底部操作栏显示
    const isChanged = options.changed === 'true' || options.changed === true;
    const isCreate = options.create === 'true' || options.create === true;
    this.setData({ changed: isChanged, create: isCreate });
    
    // 如果有productId，则从后端加载商品详情
    if (hasProductId) {
      this.getProductDetail(options.productId);
    }
    // 从编辑页面接收数据
    else if (options.data) {
      try {
        const productData = JSON.parse(options.data);
        this.setData({
          videoChanged: !!productData.videoChanged,
          // 确保使用解码后的productDetailSnapshotId
          productDetailSnapshotId: decodedSnapshotId
        });
        
        // 预处理middle_lab数据，转换为数组形式以便在WXML中使用
        const middleLabArray = [];
        const filteredMiddleLab = {};
        if (productData.middle_lab) {
          Object.keys(productData.middle_lab).forEach(key => {
            const values = productData.middle_lab[key];
            // 只接收有值的键（值不为空数组、null或undefined）
            if (values && Array.isArray(values) && values.length > 0) {
              middleLabArray.push({
                key: key,
                values: values
              });
              filteredMiddleLab[key] = values;
            }
          });
        }
        
        // 查找主营规格
        let defaultSpecification = null;
        if (productData.specifications && productData.specifications.length > 0) {
          defaultSpecification = productData.specifications.find(spec => spec.default === true);
        }
        
        // 初始化选中的规格值
        const selectedValues = {};
        
        if (defaultSpecification) {
          // 将主营规格的所有键值对添加到选中值中
          Object.keys(defaultSpecification).forEach(key => {
            // 排除非规格字段
            if (key !== 'temfileUrl' && key !== 'price' && key !== 'price1' && key !== 'default') {
              selectedValues[key] = defaultSpecification[key];
            }
          });
        } else {
          // 如果没有默认规格，为每个规格设置第一个值作为默认值
          Object.keys(filteredMiddleLab).forEach(key => {
            if (filteredMiddleLab[key] && filteredMiddleLab[key].length > 0) {
              selectedValues[key] = filteredMiddleLab[key][0];
            }
          });
        }
        
        console.log('初始化选中的规格值:', selectedValues);
        
        // 初始化轮播图，优先使用默认选中规格的图片
        let carouselImages = [];
        if (defaultSpecification && defaultSpecification.temfileUrl) {
          // 如果有默认规格且有图片，使用默认规格的图片
          carouselImages = [defaultSpecification.temfileUrl];
        } else if (productData.specifications && productData.specifications.length > 0) {
          // 否则使用第一个规格的图片（如果有）
          if (productData.specifications[0].temfileUrl) {
            carouselImages = [productData.specifications[0].temfileUrl];
          }
        }
        
        console.log('原始detailImages数据:', productData.detailImages, '类型:', typeof productData.detailImages);
        // 打印第一个键的类型（如果存在）
        if (typeof productData.detailImages === 'object' && productData.detailImages !== null) {
          const firstKey = Object.keys(productData.detailImages)[0];
          if (firstKey) {
            console.log(`detailImages键名: ${firstKey}, 类型: ${typeof firstKey}`);
            console.log(`detailImages键值类型: ${typeof productData.detailImages[firstKey]}`);
          } else {
            console.log('detailImages对象为空，没有键值对');
          }
        }
        
        // 直接使用后端返回的map格式detailImages
        let detailImages = {};
        if (typeof productData.detailImages === 'object' && productData.detailImages !== null) {
          detailImages = productData.detailImages;
        }
        
        // 获取图片总数
        const totalImages = Object.keys(detailImages).length;
        
        // 保存排序后的键（优先使用传入的 sortedDetailImageKeys）
        const sortedDetailImageKeys = (productData.sortedDetailImageKeys && Array.isArray(productData.sortedDetailImageKeys) && productData.sortedDetailImageKeys.length > 0)
          ? productData.sortedDetailImageKeys.map(k => String(k))
          : Object.keys(detailImages);
        
        this.setData({
              productName: productData.productName || '',
              productType: productData.productType || '',
              detailType: productData.detailType || '',
              middle_lab: filteredMiddleLab,
              middleLabArray: middleLabArray,
              specifications: productData.specifications || [],
              afterSalesDays: productData.afterSalesDays || 0,
              detailImages: detailImages,
              // 设置图片总数
              totalImages: totalImages,
              // 初始化当前显示的图片key
              currentImageKey: 0,
              carouselImages: carouselImages,
              videoUrl: productData.videoUrl || '',
              description: productData.description || '',
              // 初始化选中的值
              selectedValues: selectedValues,
              // 初始化价格为第一个规格的价格
              currentPrice: productData.specifications && productData.specifications.length > 0 ? productData.specifications[0].price : '0.00',
              hasProductId: hasProductId,
              // 新增：保存详情图排序键
              sortedDetailImageKeys: sortedDetailImageKeys
            });
        // 如果有默认选中的规格，更新价格
        if (Object.keys(selectedValues).length > 0) {
          this.updatePrice(selectedValues);
        }

        // 使用媒体请求工具加载轮播图、详情图片和视频本地临时路径
        const carouselUrlsLocal = (this.data.carouselImages || []).filter(url => !!url);
        if (carouselUrlsLocal.length > 0) {
          mediaRequest.requestMediaResources(carouselUrlsLocal)
            .then(results => {
              const tempCarousel = results.map(r => r.tempFilePath || r.originalUrl);
              this.setData({ carouselImages: tempCarousel });
            })
            .catch(err => { console.error('加载轮播图媒体失败:', err); });
        }
        const detailKeysLocal = Object.keys(this.data.detailImages || {});
        const detailKeysSortedLocal = detailKeysLocal.sort((a, b) => Number(a) - Number(b));
        const detailPairsLocal = detailKeysSortedLocal
          .map(k => {
            const val = this.data.detailImages[k];
            let url = '';
            if (val && typeof val === 'object' && val !== null) {
              url = typeof val.url === 'string' ? val.url : '';
            } else if (typeof val === 'string') {
              url = val;
            }
            if (url) {
              const s = String(url).trim();
              const match = s.match(/https?:\/\/[^`\s]+/);
              const cleanUrl = match ? match[0] : s.replace(/[`\"]/g, '');
              return { key: k, url: cleanUrl };
            }
            return { key: k, url: '' };
          })
          .filter(p => !!p.url);
        const detailUrlsLocal = detailPairsLocal.map(p => p.url);
        if (detailUrlsLocal.length > 0) {
          mediaRequest.requestMediaResources(detailUrlsLocal)
            .then(results => {
              const newDetailImages = { ...this.data.detailImages };
              results.forEach((res, idx) => {
                const key = detailPairsLocal[idx].key;
                const prev = newDetailImages[key] || {};
                 newDetailImages[key] = { url: (res.tempFilePath || detailPairsLocal[idx].url), mediaId: (prev.mediaId !== undefined ? prev.mediaId : -1) };
              });
              this.setData({ detailImages: newDetailImages });
            })
            .catch(err => { console.error('加载详情图片媒体失败:', err); });
        }
        if (this.data.videoUrl) {
          mediaRequest.requestMediaResource(this.data.videoUrl)
            .then(tempPath => { this.setData({ videoUrl: tempPath || this.data.videoUrl }); })
            .catch(err => { console.error('加载视频媒体失败:', err); });
        }
        
        // 初始化视频悬浮窗位置，放在轮播图右侧
        wx.getSystemInfo({ 
          success: (res) => {
            // 计算轮播图右侧的位置
            // 假设轮播图宽度为屏幕宽度，视频宽度为280rpx
            const screenWidth = res.windowWidth;
            const videoWidth = 280 * (res.windowWidth / 750); // 转换为px
            const initialLeft = screenWidth - videoWidth - 20; // 屏幕右侧留出20px边距
            const initialTop = 150; // 轮播图区域的上方位置
            
            this.setData({
              'videoPosition.left': initialLeft,
              'videoPosition.top': initialTop,
              hasProductId: hasProductId
            });
          }
        });
        
        // 启动图片显示过程（不需要imageConverter，直接使用detailImages中的URL）
    if (this.data.detailImages && this.data.totalImages > 0) {
      console.log('开始显示详情图片');
      this.setData({
        hasImageError: false,
        currentImageKey: this.data.totalImages // 直接显示所有图片
      });
    }
      } catch (e) {
        console.error('解析数据失败:', e);
      }
    }
    console.log('this.data:',this.data);
  },
  /**
   * 生命周期函数--监听页面显示
   */
  onShow: function(){
    // 页面显示时的逻辑，如数据刷新等
    console.log('页面显示，检查地址更新');
    // 检查是否有选中的地址信息
    const app = getApp();
    // 检查全局变量中的地址信息
    console.log('全局变量selectedAddress状态:', app.globalData.selectedAddress ? '存在' : '不存在');
    
    if (app.globalData.selectedAddress) {
      // 更新页面上的地址信息
      this.setData({
        address: app.globalData.selectedAddress,
        defaultAddress: app.globalData.selectedAddress // 同时更新defaultAddress
      });
      
      // 同步更新全局的defaultAddressId
      if (app.globalData.selectedAddress && app.globalData.selectedAddress.id) {
        app.globalData.defaultAddressId = app.globalData.selectedAddress.id;
        console.log('已更新全局defaultAddressId:', app.globalData.selectedAddress.id);
      }
      
      console.log('从全局变量更新地址成功:', app.globalData.selectedAddress);
      // 清除全局变量中的地址信息，避免重复使用
      app.globalData.selectedAddress = null;
      console.log('已清除全局变量中的地址信息');
    } else {
      console.log('没有检测到全局变量中的地址信息');
    }
    
    // 验证当前地址状态
    console.log('当前页面地址状态 - address:', this.data.address ? '存在' : '不存在');
    console.log('当前页面地址状态 - defaultAddress:', this.data.defaultAddress ? '存在' : '不存在');
    console.log('当前全局defaultAddressId:', app.globalData.defaultAddressId);
  },

  getProductDetail: function(productId) {
    const app = getApp();
    
    // 安全检查：确保roleData存在
    if (!app || !app.globalData || !app.globalData.roleData) {
      wx.showToast({ title: '获取角色信息失败', icon: 'error' });
      return;
    }
    wx.showLoading({ title: '加载中' });
    
    // 调用商品详情接口
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/detail`,
      method: 'POST',
      data: {
        productId: productId
      }
    }).then(res => {
      console.log('res:',res);
      // 无论成功还是失败，先关闭加载框
      wx.hideLoading();
      // 检查响应是否存在且有效
      // 对于401错误，不在这里处理，让全局的401处理机制生效
      if (!res || !res.data) {
        wx.showToast({ title: '获取商品详情失败', icon: 'error' });
        return;
      }
      
      // 只有code为200且有数据时才继续处理
      if (res.data.code !== 200 || !res.data.data) {
        // 如果不是401错误，则显示通用错误
        if (res.statusCode !== 401) {
          wx.showToast({ title: '获取商品详情失败', icon: 'error' });
        }
        return;
      }
      
      const productData = res.data.data;
      // 从响应中获取productDetailSnapshotId，优先从res.data获取，也可以从productData中获取
      const rawSnapshotId = res.data.productDetailSnapshotId || (productData && productData.productDetailSnapshotId) || '';
      
      // 解码productDetailSnapshotId，确保与从URL参数获取的处理方式一致
      const decodeProductDetailSnapshotId = (encodedId) => {
        if (!encodedId) return '';
        try {
          return decodeURIComponent(encodedId);
        } catch (e) {
          console.warn('解码productDetailSnapshotId失败，使用原始值:', encodedId);
          return encodedId;
        }
      };
      
      const decodedSnapshotId = decodeProductDetailSnapshotId(rawSnapshotId);
      console.log('从接口获取的原始productDetailSnapshotId:', rawSnapshotId);
      console.log('解码后的productDetailSnapshotId:', decodedSnapshotId);
      
      // 将解码后的productDetailSnapshotId保存到data对象中
      this.setData({ productDetailSnapshotId: decodedSnapshotId });
      
      // 预处理middle_lab数据
      const middleLabArray = [];
      const filteredMiddleLab = {};
      if (productData.middle_lab) {
        Object.keys(productData.middle_lab).forEach(key => {
          const values = productData.middle_lab[key];
          if (values && Array.isArray(values) && values.length > 0) {
            middleLabArray.push({
              key: key,
              values: values
            });
            filteredMiddleLab[key] = values;
          }
        });
      }
      
      // 处理规格数据
      const specifications = productData.specifications || [];
      
      // 查找默认规格
      let defaultSpecification = null;
      if (specifications.length > 0) {
        defaultSpecification = specifications.find(spec => spec.default === true) || specifications[0];
      }
      
      // 初始化选中的规格值
      const selectedValues = {};
      if (defaultSpecification) {
        Object.keys(defaultSpecification).forEach(key => {
          if (key !== 'temfileUrl' && key !== 'price' && key !== 'price1' && key !== 'default') {
            selectedValues[key] = defaultSpecification[key];
          }
        });
      } else {
        Object.keys(filteredMiddleLab).forEach(key => {
          if (filteredMiddleLab[key] && filteredMiddleLab[key].length > 0) {
            selectedValues[key] = filteredMiddleLab[key][0];
          }
        });
      }
        
        // 初始化轮播图
        let carouselImages = [];
        if (defaultSpecification && defaultSpecification.imageUrl) {
          carouselImages = [defaultSpecification.imageUrl];
        } else if (productData.imageUrl) {
          carouselImages = [productData.imageUrl];
        }
        
        // 直接使用后端返回的map格式detailImages
        let detailImages = {};
        if (typeof productData.detailImages === 'object' && productData.detailImages !== null) {
          detailImages = productData.detailImages;
        }
        
        // 更新页面数据
        this.setData({
          productName: productData.productName || '',
          productType: productData.productType || '',
          detailType: productData.detailType || '',
          middle_lab: filteredMiddleLab,
          middleLabArray: middleLabArray,
          specifications: specifications,
          afterSalesDays: productData.afterSalesDays || 0,
          detailImages: detailImages,
          currentImageKey: 0,
          totalImages: Object.keys(detailImages).length,
          carouselImages: carouselImages,
          videoUrl: productData.videoUrl || '',
          description: productData.description || '',
          selectedValues: selectedValues,
          currentPrice: defaultSpecification ? (defaultSpecification.price || '0.00') : '0.00',
          price1: defaultSpecification ? (defaultSpecification.price1 || '0.00') : '0.00'
        });
        
        // 使用媒体请求工具加载轮播图、详情图片和视频本地临时路径
        const carouselUrls = (this.data.carouselImages || []).filter(url => !!url);
        if (carouselUrls.length > 0) {
          mediaRequest.requestMediaResources(carouselUrls)
            .then(results => {
              const tempCarousel = results.map(r => r.tempFilePath || r.originalUrl);
              this.setData({ carouselImages: tempCarousel });
            })
            .catch(err => { console.error('加载轮播图媒体失败:', err); });
        }
        const keysRaw = (this.data.sortedDetailImageKeys && this.data.sortedDetailImageKeys.length > 0)
          ? this.data.sortedDetailImageKeys.map(k => String(k))
          : Object.keys(this.data.detailImages || {});
        const detailPairs = keysRaw
          .map(k => {
            const val = this.data.detailImages[k];
            let url = '';
            if (val && typeof val === 'object' && val !== null) {
              url = typeof val.url === 'string' ? val.url : '';
            } else if (typeof val === 'string') {
              url = val;
            }
            // 清理得到纯净的 http/https URL
            if (url) {
              const s = String(url).trim();
              const match = s.match(/https?:\/\/[^`\s]+/);
              const cleanUrl = match ? match[0] : s.replace(/[`\"]/g, '');
              return { key: k, url: cleanUrl };
            }
            return { key: k, url: '' };
          })
          .filter(p => !!p.url);
        const detailUrls = detailPairs.map(p => p.url);
        if (detailUrls.length > 0) {
          mediaRequest.requestMediaResources(detailUrls)
            .then(results => {
              const newDetailImages = { ...this.data.detailImages };
              results.forEach((res, idx) => {
                const key = detailPairs[idx].key; // 保留0起始sortindex作为键
                const prev = newDetailImages[key] || {};
                 newDetailImages[key] = { url: (res.tempFilePath || detailPairs[idx].url), mediaId: (prev.mediaId !== undefined ? prev.mediaId : -1) };
              });
              this.setData({ detailImages: newDetailImages });
            })
            .catch(err => { console.error('加载详情图片媒体失败:', err); });
        }
        if (this.data.videoUrl) {
          mediaRequest.requestMediaResource(this.data.videoUrl)
            .then(tempPath => { this.setData({ videoUrl: tempPath || this.data.videoUrl }); })
            .catch(err => { console.error('加载视频媒体失败:', err); });
        }
        
        // 初始化视频悬浮窗位置
        wx.getSystemInfo({
          success: (res) => {
            const screenWidth = res.windowWidth;
            const videoWidth = 280 * (res.windowWidth / 750);
            const initialLeft = screenWidth - videoWidth - 20;
            const initialTop = 150;
            
            this.setData({
              'videoPosition.left': initialLeft,
              'videoPosition.top': initialTop
            });
          }
        });
        
        // 启动图片显示过程（不需要imageConverter，直接使用detailImages中的URL）
    if (this.data.detailImages && this.data.totalImages > 0) {
      console.log('开始显示详情图片');
      this.setData({
        hasImageError: false,
        currentImageKey: this.data.totalImages // 直接显示所有图片
      });
    }
      }).catch(err =>{
        // 网络或其他异常时也关闭加载框
        wx.hideLoading();
        console.error('获取商品详情失败:', err);
        console.log('错误对象状态码:', err.statusCode);
        
        // 判断是否为401错误
        const is401Error = err && err.statusCode === 401;
        
        // 对于401错误，不在这里处理，让全局的401处理机制生效
        // 由于我们在app.js中已经添加了'未登录'提示，这里只需跳过本地提示即可
        if (!is401Error) {
          wx.showToast({ title: '网络请求失败', icon: 'error' });
        }
      })
  },
      
  
  // 视频触摸开始事件
  onVideoTouchStart: function(e) {
    // 记录触摸开始的位置和视频当前位置
    this.startX = e.touches[0].clientX;
    this.startY = e.touches[0].clientY;
    this.videoLeft = this.data.videoPosition.left;
    this.videoTop = this.data.videoPosition.top;
  },
  
  /**
   * 地址区域点击事件，跳转到地址库页面
   */
  onAddressTap: function() {
    // 跳转到地址库页面，并指定打开收货地址标签页
    // 确保地址库页面知道来源是商品详情页
    wx.navigateTo({
      url: '/subpages/addressList/addressList?source=productDetail&defaultTab=receiving',
      success: function(res) {
        console.log('成功跳转到地址库页面');
      },
      fail: function(err) {
        console.error('跳转到地址库页面失败:', err);
      }
    });
  },

  // 提交按钮点击事件
  onSubmitTap: function() {
    wx.showLoading({ title: '提交中' });
    console.log('videoUrl:',this.data.videoUrl);
    const { productName, productType, specifications, detailImages, afterSalesDays } = this.data;
    
    // 1. 检查商品名称不能为空
    if (!productName || productName.trim() === '') {
      wx.showToast({
        title: '商品名称不能为空',
        icon: 'none',
        duration: 2000
      });
      wx.hideLoading();
      return;
    }
    
    // 2. 检查类型不能为空
    if (!productType || productType.trim() === '') {
      wx.showToast({
        title: '商品类型不能为空',
        icon: 'none',
        duration: 2000
      });
      wx.hideLoading();
      return;
    }
    
    // 3. 检查主营规格不能为空
    if (!specifications || specifications.length === 0) {
      wx.showToast({
        title: '主营规格不能为空',
        icon: 'none',
        duration: 2000
      });
      wx.hideLoading();
      return;
    }

    // 新增：检查每个规格图片不能为空
    const hasEmptySpecImage = (specifications || []).some(s => {
      const url = s.temfileUrl || s.imageUrl || '';
      return !url || String(url).trim() === '';
    });
    if (hasEmptySpecImage) {
      wx.showToast({ title: '规格图片不能为空', icon: 'none', duration: 2000 });
      wx.hideLoading();
      return;
    }
    
    // 查找默认规格（如果没有明确指定，使用第一个）
    const defaultSpec = specifications.find(spec => spec.default === true) || specifications[0];
    
    // 4. 检查主营规格的temfileUrl不能为空
    if (!defaultSpec.temfileUrl || defaultSpec.temfileUrl.trim() === '') {
      wx.showToast({
        title: '主营规格的图片不能为空',
        icon: 'none',
        duration: 2000
      });
      wx.hideLoading();
      return;
    }
    
    // 5. 检查主营规格的price必须大于0
    const price = parseFloat(defaultSpec.price);
    if (isNaN(price) || price <= 0) {
      wx.showToast({
        title: '主营规格的价格必须大于0',
        icon: 'none',
        duration: 2000
      });
      wx.hideLoading();
      return;
    }
    
    // 检查主营规格的price1必须大于0
    const price1 = parseFloat(defaultSpec.price1 || 0);
    if (isNaN(price1) || price1 <= 0) {
      wx.showToast({
        title: '主营规格的原价必须大于0',
        icon: 'none',
        duration: 2000
      });
      return;
    }
    
    // 6. 检查详情图片不能为空
    if (!detailImages || Object.keys(detailImages).length === 0) {
      wx.showToast({
        title: '详情图片不能为空',
        icon: 'none',
        duration: 2000
      });
      return;
    }

    // 7. 检查售后期限大于等于0
    const afterSales = parseInt(afterSalesDays);
    if (isNaN(afterSales) || afterSales < 0) {
      wx.showToast({
        title: '售后期限必须大于等于0',
        icon: 'none',
        duration: 2000
      });
      return;
    }
    
    // 8. 检查所有规格的库存必须大于等于0
    for (let i = 0; i < specifications.length; i++) {
      const spec = specifications[i];
      const inventory = parseInt(spec.inventory);
      if (isNaN(inventory) || inventory < 0) {
        wx.showToast({
          title: `规格组合 ${i + 1} 的库存必须大于等于0`,
          icon: 'none',
          duration: 2000
        });
        return;
      }
    }
    // 转换媒体为base64
    app.globalData.images = {};
    const imageConverter = require('../../../utils/imageConverter');
    
    // 添加图片处理失败标志
    let hasImageError = false;
    // 收集详情图片转换结果
    let detailImageEntries = [];
    
    // 首先创建一个处理视频的Promise，如果videoUrl为空则直接resolve
    let videoPromise;
    if (this.data.videoUrl && this.data.videoUrl.trim() !== ''&& this.data.videoChanged) {
      videoPromise = imageConverter.conversionAddressToBase64(this.data.videoUrl, 'PRODUCTVIDEO', 'true')
        .catch(err => {
          console.error('处理视频失败:', err);
          hasImageError = true;
        });
    } else {
      videoPromise = Promise.resolve();
    }
    videoPromise
      .then(() => {
        // 处理detailImages，无论视频处理是否成功，都继续执行
        if (this.data.detailImages && Object.keys(this.data.detailImages).length > 0) {
          const keys = (this.data.sortedDetailImageKeys && this.data.sortedDetailImageKeys.length > 0)
            ? this.data.sortedDetailImageKeys.map(k => String(k))
            : Object.keys(this.data.detailImages || {});
          console.log('keys:',keys);
          console.log('this.data.detailImages:',this.data.detailImages);
          // 串行转换以保持顺序一致，并在每步添加轻微延迟
          let sequence = Promise.resolve();
          const results = [];
          keys.forEach(key => {
            sequence = sequence.then(() => {
              const item = this.data.detailImages[key] || {};
              const url = item.url || '';
              const mediaId = (item.mediaId !== undefined) ? item.mediaId : (/^\d+$/.test(String(key)) ? Number(key) : -1);
              const isNew = mediaId === -1;
              if (!url) {
                results.push({ key, url: '', mediaId });
                return Promise.resolve();
              }
              if (isNew) {
                return imageConverter.conversionAddressToBase64(url, 'PRODUCTDETAIL', 'true')
                  .then(encoded => { results.push({ key, url: encoded, mediaId: -1 }); })
                  .catch(() => { results.push({ key, url, mediaId: -1 }); })
                  .then(() => new Promise(resolve => setTimeout(resolve, 30)));
              }
              results.push({ key, url, mediaId });
              return Promise.resolve();
            });
          });
          return sequence.then(() => results);
        }
        return Promise.resolve([]);
      })
       .then((entries) => {
         detailImageEntries = entries || [];
        // 处理specifications
        if (this.data.specifications && this.data.specifications.length > 0) {
          // 创建顺序执行的Promise链，每处理1个文件延迟30毫秒
          let sequence = Promise.resolve();
          
          this.data.specifications.forEach(element => {
            sequence = sequence.then(() => {
              if (element.temfileUrl && element.temfileUrl.trim() !== '' && element.imageUrl === 'changed') {
                // 转换图片
                return imageConverter.conversionAddressToBase64(element.temfileUrl, 'SPECIFICATIONS', 'true')
                  .catch(err => {
                    console.error('处理规格图片失败:', err);
                    hasImageError = true;
                    return null;
                  })
                  .then(result => {
                    // 图片转换完成后延迟30毫秒
                    return new Promise(resolve => {
                      setTimeout(() => {
                        resolve(result);
                      }, 30);
                    });
                  });
              }
              return Promise.resolve();
            });
          });
          return sequence;
        }
        return Promise.resolve();
      })
      .then(() => {
        // 检查是否有图片处理失败
        if (hasImageError) {
          wx.showToast({
            title: '图片处理失败，请重新点击提交',
            icon: 'none',
            duration: 2000
          });
          wx.hideLoading();
          return;
        }
        
        // 准备提交数据，确保库存是数字类型
        const submitDetailImages = {};
        (detailImageEntries || []).forEach(entry => {
          if (!entry || !entry.key) return;
          submitDetailImages[entry.key] = { url: entry.url, mediaId: entry.mediaId };
        });
        const submitData = {
          productName: this.data.productName,
          productType: this.data.productType,
          detailType: this.data.detailType,
          middle_lab: this.data.middle_lab,
          specifications: this.data.specifications.map(spec => ({
            ...spec,
            // 确保库存是数字类型
            inventory: parseInt(spec.inventory) || 0
          })),
          afterSalesDays: parseInt(this.data.afterSalesDays) || 0,
          description: this.data.description,
          meidas: app.globalData.images,
          videoChanged:this.data.videoChanged,
          detailImages: submitDetailImages
        };
        
        // 当更新商品且存在productDetailSnapshotId时，添加到提交数据中
        if (this.data.productDetailSnapshotId) {
          submitData.productDetailSnapshotId = this.data.productDetailSnapshotId;
          console.log('添加productDetailSnapshotId到提交数据:', this.data.productDetailSnapshotId);
        }
        console.log('submitData:', submitData);
        // 提交到后端
        wx.showLoading({ title: '提交中' });
        const endpoint = this.data.create ? '/product/create' : (this.data.changed ? '/product/update' : '/product/create');
        app.request({
          url: app.globalData.baseUrl + endpoint,
          method: 'POST',
          data: submitData,
          header: {
            'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
            'content-type': 'application/json'
          }
        }).then(uploadRes => {
          console.log((this.data.create ? '创建成功' : '更新成功') + ':', uploadRes.data);
          wx.hideLoading();
          wx.showToast({
            title: this.data.create ? '提交成功' : '更新成功',
            icon: 'success',
            duration: 2000
          });
        }).catch(error => {
          console.error('创建失败：', JSON.stringify(error));
          wx.hideLoading();
          
          // 处理错误信息显示
          let errorMessage = '提交失败，请稍后重试';
          
          // 尝试从不同可能的位置获取错误信息
          if (error.response && error.response.data) {
            // 服务端返回的错误结构
            errorMessage = error.response.data.error || error.response.data.message || errorMessage;
          } else if (error.data) {
            // 自定义request可能的结构
            errorMessage = error.data.error || error.data.message || errorMessage;
          } else if (error.errMsg) {
            // 微信API的错误信息
            errorMessage = error.errMsg;
          }
          
          // 显示错误信息
          wx.showToast({
            title: errorMessage,
            icon: 'error',
            duration: 2000
          });
          
          // 记录状态码和错误信息用于调试
          if(error.statusCode) {
            console.error('错误状态码:', error.statusCode);
          }
          if(error.errMsg) {
            console.error('错误信息:', error.errMsg);
          }
        });
      })
      .catch(err => {
        console.error('整体处理过程中出错:', err);
        wx.hideLoading();
      });
  },
  
  // 视频触摸移动事件
  onVideoTouchMove: function(e) {
    // 计算移动距离
    const moveX = e.touches[0].clientX - this.startX;
    const moveY = e.touches[0].clientY - this.startY;
    
    // 更新视频位置
    const newLeft = this.videoLeft + moveX;
    const newTop = this.videoTop + moveY;
    
    // 获取系统信息以限制视频移动范围
    wx.getSystemInfo({
      success: (res) => {
        const screenWidth = res.windowWidth;
        const screenHeight = res.windowHeight;
        const videoWidth = 280 * (res.windowWidth / 750); // 转换为px
        const videoHeight = 200 * (res.windowWidth / 750); // 转换为px
        
        // 限制视频不能移出屏幕
        const boundedLeft = Math.max(0, Math.min(newLeft, screenWidth - videoWidth));
        const boundedTop = Math.max(0, Math.min(newTop, screenHeight - videoHeight));
        
        this.setData({
          'videoPosition.left': boundedLeft,
          'videoPosition.top': boundedTop
        });
      }
    });
  },
  
  // 视频点击事件
  onVideoClick: function() {
    // 防止点击视频时触发拖动事件
    // 可以在这里添加视频播放/暂停的切换逻辑
  },

  // 选择规格
  selectSpecification: function(e) {
    // 规格切换时打印当前规格键值定义与规格列表
    console.log('规格切换触发，当前 middle_lab:', this.data.middle_lab);
    console.log('规格切换触发，当前 specifications:', this.data.specifications);
    const key = e.currentTarget.dataset.key;
    const value = e.currentTarget.dataset.value;
    
    console.log('选择规格 - 键:', key, '值:', value);
    
    // 更新选中的规格值
    const selectedValues = {...this.data.selectedValues || {}};
    selectedValues[key] = value;
    
    // 立即更新数据
    this.setData({ 
      selectedValues: selectedValues
    });
    
    // 立即更新价格和图片
    this.updatePrice(selectedValues);
    
    console.log('选择规格后，selectedValues:', selectedValues);
  },

  // 根据选择的规格组合更新价格和图片
  updatePrice: function(selectedValues) {
    const specifications = this.data.specifications;
    let matchedSpecification = null;
    
    console.log('更新价格 - 当前选择的规格值:', selectedValues);
    console.log('可用的规格列表数量:', specifications.length);
    
    // 检查是否有选中的规格值和可用的规格列表
    if (specifications && specifications.length > 0) {
      // 获取所有规格键
      const middleLabKeys = Object.keys(this.data.middle_lab);
      console.log('规格键列表:', middleLabKeys);
      
      // 精确匹配逻辑：找到与选中值完全匹配的规格
      matchedSpecification = specifications.find(spec => {
        // 检查规格中是否包含所有需要的规格键，并且值匹配
        return middleLabKeys.every(key => {
          // 确保规格和选中值中都有该键
          if (!spec.hasOwnProperty(key) || !selectedValues.hasOwnProperty(key)) {
            return false;
          }
          
          const specValue = spec[key];
          const selectedValue = selectedValues[key];
          console.log(`匹配检查 - 键: ${key}, 规格值: ${specValue}, 选中值: ${selectedValue}`);
          
          // 字符串值的精确匹配
          return String(specValue) === String(selectedValue);
        });
      });
      
      // 如果没有精确匹配，尝试部分匹配或使用第一个规格
      if (!matchedSpecification) {
        console.log('未找到精确匹配的规格，尝试查找第一个规格');
        matchedSpecification = specifications[0];
      }
    }
    
    // 如果找到规格（精确或默认），更新价格和轮播图
    if (matchedSpecification) {
      console.log('使用规格组合:', matchedSpecification);
      // 规格图片URL：优先temfileUrl，其次imageUrl，并做URL清洗
      const rawSpecUrl = matchedSpecification.temfileUrl ? matchedSpecification.temfileUrl : (matchedSpecification.imageUrl || '');
      let specImageUrl = '';
      if (rawSpecUrl) {
        let s = String(rawSpecUrl).trim();
        const urlMatch = s.match(/https?:\/\/[^`\s]+/);
        specImageUrl = urlMatch ? urlMatch[0] : s.replace(/[`"]/g, '');
      }
      const carouselImages = specImageUrl ? [specImageUrl] : [];
      
      // 考虑数量因素，计算总价
      const quantity = this.data.quantity || 1;
      const unitPrice = matchedSpecification.price !== undefined ? matchedSpecification.price : 0;
      const unitPrice1 = matchedSpecification.price1 !== undefined ? matchedSpecification.price1 : 0;
      const totalPrice = unitPrice * quantity;
      const totalPrice1 = unitPrice1 * quantity;
      
      // 立即更新数据（先显示原始URL，随后用本地临时路径替换）
      const updates = {
        unitPrice: unitPrice, // 单价
        unitPrice1: unitPrice1, // 原价单价
        currentPrice: totalPrice.toFixed(2), // 总价
        price1: totalPrice1.toFixed(2) // 原价总价
      };
      if (specImageUrl) {
        updates.carouselImages = carouselImages;
      }
      this.setData(updates);
      
      // 使用媒体请求工具替换为本地临时路径
      if (specImageUrl) {
        mediaRequest.requestMediaResource(specImageUrl)
          .then(tempPath => {
            const finalPath = tempPath || specImageUrl;
            // 仅当路径有变化或第一次处理时更新
            if (!this.data.carouselImages || this.data.carouselImages[0] !== finalPath) {
              this.setData({ carouselImages: [finalPath] });
            }
          })
          .catch(err => {
            console.error('规格图片媒体加载失败:', err);
          });
      }
      
      console.log('成功更新价格和图片 - 单价:', unitPrice, '单价原价:', unitPrice1, '数量:', quantity, '总价:', totalPrice, '原价总价:', totalPrice1);
    } else {
      console.log('没有可用的规格数据，保持默认价格');
    }
  },

 

  // 预览图片（统一使用单图预览工具）
  previewImage: function(e) {
    const { index, source, key } = e.currentTarget.dataset || {};
    if (source === 'detail') {
      const k = (key !== undefined && key !== null) ? key : ((index !== undefined && index !== null) ? index : 0);
      const targetKey = String(k);
      const val = this.data.detailImages && this.data.detailImages[targetKey];
      const url = (val && typeof val === 'object' && val !== null) ? (typeof val.url === 'string' ? val.url : '') : (val || '');
      previewImageSingle(url, { showmenu: true });
    } else {
      const i = (index !== undefined && index !== null) ? index : 0;
      const url = (this.data.carouselImages && this.data.carouselImages[i]) ? this.data.carouselImages[i] : '';
      previewImageSingle(url, { showmenu: true });
    }
  },

  // 店铺按钮点击
  onShopTap: function() {
    wx.showToast({
      title: '店铺功能待实现',
      icon: 'none'
    });
  },
  
  // 预览完整图片（统一使用单图预览工具）
  onPreviewFullImage: function() {
    // 优先预览当前显示的图片（详情或轮播的当前）
    const currentKey = (this.data.currentImageKey || 0);
    const detailUrl = this.data.detailImages && this.data.detailImages[currentKey ? currentKey.toString() : ''] || '';
    const url = detailUrl || (this.data.carouselImages && this.data.carouselImages[this.data.loadedImageIndex] || '');
    previewImageSingle(url, { showmenu: true });
  },

  // 收藏按钮点击
  onFavoriteTap: function() {
    wx.showToast({
      title: '收藏功能待实现',
      icon: 'none'
    });
  },

  // 客服按钮点击
  onServiceTap: function() {
    wx.showToast({
      title: '客服功能待实现',
      icon: 'none'
    });
  },

  // 单独购买按钮点击
  onBuyNowTap: function() {
   this.onGroupBuyTap('单独购买');
  },

  // 拼团按钮点击
  onGroupBuyTap: function(purchase) {
    // 获取选中的规格
    const selectedValues = this.data.selectedValues || {};
    
    // 查找匹配的规格信息
    const specifications = this.data.specifications;
    let matchedSpecification = null;
    const middleLabKeys = Object.keys(this.data.middle_lab);
    
    if (specifications && specifications.length > 0) {
      matchedSpecification = specifications.find(spec => {
        return middleLabKeys.every(key => {
          if (!spec.hasOwnProperty(key) || !selectedValues.hasOwnProperty(key)) {
            return false;
          }
          return String(spec[key]) === String(selectedValues[key]);
        });
      });
      
      if (!matchedSpecification) {
        matchedSpecification = specifications[0];
      }
    }
    
    if (!matchedSpecification) {
      wx.showToast({
        title: '请选择商品规格',
        icon: 'none'
      });
      return;
    }
    
    // 准备提交给服务端的数据
    const submitData = {
      snapshotId: this.data.productDetailSnapshotId,
      receivingAddressId: app.globalData.defaultAddressId, // 假设使用默认收货地址或默认值
      selectedSpecificationId: matchedSpecification.id, // 对应后端的selectedSpecificationId参数
      // 三元运算符 - 检查是否为事件对象或空值
      purchaseWay: typeof purchase === 'object' || purchase === null || purchase === undefined || purchase === '' ? '拼团' : purchase, // 购买方式
      quantity: this.data.quantity || 1 // 使用用户选择的购买数量
    };
    
    console.log('提交拼团订单数据:', submitData);
    
    // 使用app.request和promise链提交请求
    wx.showLoading({ title: '提交中' });
    app.request({
      url: app.globalData.baseUrl + '/order/create',
      method: 'POST',
      data: submitData,
      header: {
        'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
        'content-type': 'application/json'
      }
    }).then(res => {
      wx.hideLoading();
      console.log('拼团订单创建成功:', res.data);
      
      // 服务端成功响应后，显示自定义支付子框架
      if (res.data && res.data.orderId && res.data.amountOrder !== undefined) {
        // 设置支付子框架数据
        this.setData({
          showPaymentModal: true,
          orderId: res.data.orderId,
          orderAmount: res.data.amountOrder,
          // 设置订单商品图片，使用轮播图的第一张图片
          orderProductImage: this.data.carouselImages && this.data.carouselImages.length > 0 ? this.data.carouselImages[0] : '',
          // 格式化选中的规格信息
          selectedSpecifications: this.formatSelectedSpecifications()
        });
      } else {
        wx.showToast({
          title: '订单创建成功，但缺少支付信息',
          icon: 'none'
        });
      }
    }).catch(error => {
      wx.hideLoading();
      console.error('拼团订单创建失败:', error);
      // 正确处理400错误，从error.response.data中获取错误信息
      let errorMsg = '创建订单失败';
      if (error.response && error.response.data) {
        if (error.response.statusCode === 400) {
          // 400错误，显示服务器返回的具体错误信息
          errorMsg = error.response.data.message || error.response.data.error || errorMsg;
        } else if (error.response.data.message) {
          // 其他错误，显示服务器返回的消息
          errorMsg = error.response.data.message;
        }
      } else if (error.message) {
        // 如果没有response，使用error.message
        errorMsg = error.message;
      }
      wx.showToast({
        title: errorMsg,
        icon: 'none',
        duration: 2000
      });
    });
  },
  // 格式化选中的规格信息
  formatSelectedSpecifications: function() {
    const selectedValues = this.data.selectedValues;
    const middleLabArray = this.data.middleLabArray;
    let specifications = [];
    
    middleLabArray.forEach(item => {
      if (selectedValues[item.key]) {
        specifications.push(`${item.key}: ${selectedValues[item.key]}`);
      }
    });
    
    return specifications.join('，');
  },
  
  // 关闭支付子框架
  closePaymentModal: function() {
    this.setData({
      showPaymentModal: false
    });
  },
  
  // 选择支付方式
  selectPaymentMethod: function(e) {
    const method = e.currentTarget.dataset.method;
    this.setData({
      selectedPaymentMethod: method
    });
  },
  
  // 立即支付按钮点击事件
  onPayNow: function() {
    const orderId = this.data.orderId;
    const paymentMethod = this.data.selectedPaymentMethod;
    
    console.log('开始支付流程:', {
      orderId: orderId,
      paymentType: paymentMethod
    });
    
    // 只有微信支付才需要调用prepay接口
    if (paymentMethod !== 'wechat') {
      wx.showToast({
        title: '暂不支持该支付方式',
        icon: 'none'
      });
      return;
    }
    
    // 调用prepay接口获取支付参数
    wx.showLoading({ title: '准备支付中' });
    app.request({
      url: app.globalData.baseUrl + '/order/prepay',
      method: 'POST',
      data: {
        orderId: orderId
      },
      header: {
        'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
        'content-type': 'application/json'
      }
    }).then(res => {
      wx.hideLoading();
      console.log('prepay接口响应:', res);
      
      // 关闭支付子框架
      this.closePaymentModal();
      
      // 检查响应是否有效
      if (!res || !res.data || res.data.code !== 200 || !res.data.data) {
        wx.showToast({
          title: '获取支付参数失败',
          icon: 'none'
        });
        return;
      }
      
      // 解析支付参数
      const prepayParams = res.data.data;
      console.log('准备支付参数:', prepayParams);
      
      // 调用微信支付API
      wx.requestPayment({
        timeStamp: prepayParams.timeStamp,
        nonceStr: prepayParams.nonceStr,
        package: prepayParams.package,
        signType: prepayParams.signType,
        paySign: prepayParams.paySign,
        success: function(res) {
          console.log('支付成功:', res);
          wx.showToast({
            title: '支付成功',
            icon: 'success'
          });
          // 可以在这里添加支付成功后的逻辑，如跳转到订单详情页
        },
        fail: function(err) {
          console.log('支付失败:', err);
          if (err.errMsg.indexOf('cancel') !== -1) {
            wx.showToast({
              title: '支付已取消',
              icon: 'none'
            });
          } else {
            wx.showToast({
              title: '支付失败',
              icon: 'none'
            });
          }
        },
        complete: function(res) {
          console.log('支付流程结束:', res);
        }
      });
    }).catch(error => {
      wx.hideLoading();
      console.error('调用prepay接口失败:', error);
      
      // 关闭支付子框架
      this.closePaymentModal();
      
      // 处理错误信息
      let errorMsg = '获取支付参数失败';
      if (error.response && error.response.data) {
        if (error.response.statusCode === 400) {
          errorMsg = error.response.data.message || error.response.data.error || errorMsg;
        } else if (error.response.data.message) {
          errorMsg = error.response.data.message;
        }
      } else if (error.message) {
        errorMsg = error.message;
      }
      wx.showToast({
        title: errorMsg,
        icon: 'none'
      });
    });
  },
  
  onUnload: function() {
    console.log('use onUnload');
    app.globalData.images = {}
  },
  
  // 减少购买数量
  decreaseQuantity: function() {
    let currentQuantity = this.data.quantity || 1;
    if (currentQuantity > 1) {
      this.setData({
        quantity: currentQuantity - 1
      });
      // 更新价格显示
      this.updatePrice(this.data.selectedValues);
    }
  },
  
  // 增加购买数量
  increaseQuantity: function() {
    let currentQuantity = this.data.quantity || 1;
    if (currentQuantity < 1000) {
      this.setData({
        quantity: currentQuantity + 1
      });
      // 更新价格显示
      this.updatePrice(this.data.selectedValues);
    } else {
      wx.showToast({
        title: '购买数量不能超过1000',
        icon: 'none'
      });
    }
  }
});