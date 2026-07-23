// 商品修改页面（布局与商品编辑页一致），支持详情图排序与“匹配旧数据”占位逻辑
const app = getApp();

const mediaRequest = require('../../../utils/mediaRequest.js');

Page({
  data: {
    productId: '',
    productName: '',
    productType: '咸水',
    productTypeIndex: 0, // 默认索引0
    productTypes: ['咸水', '淡水'],
    // 商品详情类型
    detailType: '活鲜', // 默认活鲜
    detailTypeIndex: 0, // 默认索引0
    detailTypes: ['活鲜', '冰鲜', '冻品', '干货', '幼苗', '即食产品', '水产设备'],
    // 源数据：从 /product/detail 返回
    sourceData: null,

    // 中台标签与规格
    middle_lab: {},
    labKeys: [],
    specifications: [],

    // 售后、视频、详情图与说明
    afterSalesDays: 0,
    videoUrl: '',
    originalVideoLocalUrl: '',
    detailImages: {}, // map：key 为真实 mediaId（或新图的临时ID），value 为 URL
    imageOrder: [],   // 数组：维护展示顺序；新增图片 append 在最后
    description: '',
    // 添加：标签名编辑状态与输入缓存
    editingLabelKey: '',
    labelNameInput: ''
  },

  onShow() {
    // 回到页面不重新拉取详情，保留已修改数据
  },
  
  // 页面加载：仅首次加载时请求详情
  onLoad(options) {
    const productId = (options && (options.productId || options.id)) ? (options.productId || options.id) : '';
    console.log('onload');
    if (productId) {
      this.setData({ productId });
      this.getProductDetail(productId);
    }
  },

  // 获取商品详情（复用编辑页模式）
  getProductDetail(productId) {
    if (!app || !app.globalData || !app.globalData.roleData) {
      wx.showToast({ title: '获取角色失败', icon: 'error' });
      return;
    }
    const accessToken = app.globalData.roleData.accessToken;
    wx.showLoading({ title: '加载中' });

    app.request({
      url: `${app.globalData.baseUrl || ''}/product/detail`,
      method: 'POST',
      data: { productId },
      header: {
        'Authorization': `Bearer ${accessToken}`,
        'Content-Type': 'application/json'
      }
    }).then(res => {
      console.log('res:',res);
      // 对于401错误，不在这里处理，让全局的401处理机制生效
      if (!res || !res.data) {
        wx.showToast({ title: '获取详情失败', icon: 'error' });
        return;
      }
      
      // 只有code为200且有数据时才继续处理
      if (res.data.code !== 200 || !res.data.data) {
        // 如果不是401错误，则显示通用错误
        if (res.statusCode !== 401) {
          wx.showToast({ title: '获取详情失败', icon: 'error' });
        }
        return;
      }
      const productData = res.data.data;

      // middle_lab 与 labKeys（标准化并去重）
       const rawMiddleLab = productData.middle_lab || {};
       const middle_lab = {};
       Object.keys(rawMiddleLab).forEach(k => {
         const arr = Array.isArray(rawMiddleLab[k]) ? rawMiddleLab[k] : [];
         const normalizedArr = arr
           .map(v => (typeof v === 'string' ? v.trim() : v))
           .filter(v => v !== '' && v !== null && v !== undefined);
         const uniqueArr = Array.from(new Set(normalizedArr));
         middle_lab[k] = uniqueArr;
       });
       const labKeys = Object.keys(middle_lab);

      // 规格（保持编辑页字段形态）
      let specifications = [];
      if (Array.isArray(productData.specifications)) {
        specifications = productData.specifications.map(spec => ({
          ...spec,
          temfileUrl: spec.imageUrl || '',
          price1: (spec.price1 != null ? spec.price1 : ''),
          price: (spec.price != null ? spec.price : ''),
          inventory: (spec.inventory != null ? String(spec.inventory) : '0'),
          default: !!spec.default
        }));
      }

      // 详情图：对象键即真实 mediaId；按当前对象键顺序初始化 imageOrder
      const detailImages = (typeof productData.detailImages === 'object' && productData.detailImages) ? productData.detailImages : {};
      const mediaId = Object.keys(detailImages);
      const numericKeys = mediaId.filter(k => /^\d+$/.test(k)).sort((a, b) => Number(a) - Number(b));
      const otherKeys = mediaId.filter(k => !/^\d+$/.test(k));
      const imageOrder = [...numericKeys, ...otherKeys];

      // 1. 先显示基本信息，不等待媒体资源加载
      this.setData({
        sourceData: productData,
        productName: productData.productName || '',
        productType: productData.productType || '咸水',
        productTypeIndex: productData.productType === '淡水' ? 1 : 0, // 默认咸水
        detailType: productData.detailType || '活鲜', // 默认活鲜
        detailTypeIndex: this.data.detailTypes.indexOf(productData.detailType || '活鲜'),
        middle_lab,
        labKeys,
        specifications,
        afterSalesDays: productData.afterSalesDays || 0,
        videoUrl: productData.videoUrl || '',
        originalVideoLocalUrl: productData.videoUrl || '',
        detailImages,
        imageOrder,
        description: productData.description || '',
        productDetailSnapshotId: res.data.productDetailSnapshotId || ''
      });

      // 隐藏加载提示，显示媒体加载中
      wx.hideLoading();
      
      // 收集所有需要加载的媒体资源URL
      const mediaUrls = [];
      
      // 收集规格图片URL
      specifications.forEach(spec => {
        if (spec.imageUrl && typeof spec.imageUrl === 'string') {
          mediaUrls.push(spec.imageUrl);
        }
      });
      
      // 收集详情图片URL
      Object.values(detailImages).forEach(value => {
        const url = (value && typeof value === 'object' && value !== null) ? value.url : '';
        if (url && typeof url === 'string') {
          mediaUrls.push(url);
        }
      });
      
      // 收集视频URL
      const videoUrl = productData.videoUrl || '';
      if (videoUrl && typeof videoUrl === 'string') {
        mediaUrls.push(videoUrl);
      }
      
      // 2. 异步加载媒体资源
      if (mediaUrls.length > 0) {
        // 显示媒体加载提示
        wx.showToast({
          title: '媒体加载中',
          icon: 'loading',
          duration: 0, // 持续显示
          mask: false
        });
        
        // 批量请求媒体资源
        mediaRequest.requestMediaResources(mediaUrls)
          .then(mediaResults => {
            // 隐藏媒体加载提示
            wx.hideToast();
            
            // 创建URL映射
            const urlMap = {};
            mediaResults.forEach(result => {
              if (result.success !== false) { // 只要不是明确失败就使用
                urlMap[result.originalUrl] = result.tempFilePath;
              } else {
                // 失败时使用原始URL作为后备
                urlMap[result.originalUrl] = result.originalUrl;
              }
            });
            
            // 处理详情图片：保留对象结构并更新url字段
            const processedDetailImages = {};
            Object.keys(detailImages).forEach(key => {
              const value = detailImages[key];
              const current = (value && typeof value === 'object' && value !== null)
                ? value
                : { url: (typeof value === 'string' ? value : ''), mediaId: -1 };
              const rawUrl = current.url || '';
              if (rawUrl) {
                processedDetailImages[key] = { ...current, url: (urlMap[rawUrl] || rawUrl) };
              }
            });
            
            // 处理视频URL
            const processedVideoUrl = urlMap[videoUrl] || videoUrl;
            
            // 处理规格图片：只更新当前规格数组中的媒体资源URL，保留其他修改
            const currentSpecifications = [...this.data.specifications];
            const updatedSpecifications = currentSpecifications.map(currentSpec => {
              // 找到原始规格数据中对应的项，用于获取imageUrl
              const originalSpec = specifications.find(spec => {
                // 通过规格值组合来匹配对应的规格项
                const currentValues = Object.entries(currentSpec)
                  .filter(([key]) => key !== 'temfileUrl' && key !== 'price1' && key !== 'price' && key !== 'inventory' && key !== 'default' && key !== 'imageUrl')
                  .sort(([a], [b]) => a.localeCompare(b));
                const originalValues = Object.entries(spec)
                  .filter(([key]) => key !== 'temfileUrl' && key !== 'price1' && key !== 'price' && key !== 'inventory' && key !== 'default' && key !== 'imageUrl')
                  .sort(([a], [b]) => a.localeCompare(b));
                
                return JSON.stringify(currentValues) === JSON.stringify(originalValues);
              });
              
              // 如果找到对应的原始规格项，并且有imageUrl，则更新temfileUrl
              if (originalSpec && originalSpec.imageUrl) {
                return {
                  ...currentSpec,
                  temfileUrl: urlMap[originalSpec.imageUrl] || originalSpec.imageUrl
                };
              }
              
              // 否则返回当前规格项
              return currentSpec;
            });
            
            // 更新媒体资源数据
            this.setData({
              specifications: updatedSpecifications,
              detailImages: processedDetailImages,
              videoUrl: processedVideoUrl,
              originalVideoLocalUrl: processedVideoUrl || ''
            });
          })
          .catch(error => {
            console.error('请求媒体资源失败:', error);
            // 隐藏媒体加载提示
            wx.hideToast();
            
            // 失败时使用原始URL，确保规格图片显示
            const currentSpecifications = [...this.data.specifications];
            const fallbackSpecifications = currentSpecifications.map(currentSpec => {
              // 找到原始规格数据中对应的项，用于获取imageUrl
              const originalSpec = specifications.find(spec => {
                // 通过规格值组合来匹配对应的规格项
                const currentValues = Object.entries(currentSpec)
                  .filter(([key]) => key !== 'temfileUrl' && key !== 'price1' && key !== 'price' && key !== 'inventory' && key !== 'default' && key !== 'imageUrl')
                  .sort(([a], [b]) => a.localeCompare(b));
                const originalValues = Object.entries(spec)
                  .filter(([key]) => key !== 'temfileUrl' && key !== 'price1' && key !== 'price' && key !== 'inventory' && key !== 'default' && key !== 'imageUrl')
                  .sort(([a], [b]) => a.localeCompare(b));
                
                return JSON.stringify(currentValues) === JSON.stringify(originalValues);
              });
              
              // 如果找到对应的原始规格项，并且有imageUrl，则更新temfileUrl
              if (originalSpec && originalSpec.imageUrl) {
                return {
                  ...currentSpec,
                  temfileUrl: originalSpec.imageUrl || ''
                };
              }
              
              // 否则返回当前规格项
              return currentSpec;
            });
            
            // 更新失败状态
            this.setData({
              specifications: fallbackSpecifications
            });
          });
      } else {
        // 没有媒体资源需要处理，直接隐藏加载提示
        wx.hideLoading();
      }
      console.log('this.data.detailImages:',this.data.detailImages);
    }).catch(err => {
      console.error('获取商品详情失败:', err);
      console.log('错误对象状态码:', err.statusCode);
      
      // 判断是否为401错误
      const is401Error = err && err.statusCode === 401;
      
      // 对于401错误，不在这里处理，让全局的401处理机制生效
      // 由于我们在app.js中已经添加了'未登录'提示，这里只需跳过本地提示即可
      if (!is401Error) {
        wx.showToast({ title: '网络错误', icon: 'error' });
      }
    }).finally(() => {
      wx.hideLoading();
    });
  },

  // ===== 中台标签与规格：简化的输入处理 =====
  updateLabKeys() {
    const labKeys = Object.keys(this.data.middle_lab || {});
    this.setData({ labKeys });
  },

  // 添加标签（占位，沿用编辑页交互风格）
  onAddSpecificationLabel() {
    const middle_lab = { ...this.data.middle_lab };
    // 使用临时键，进入“编辑标签名”模式
    const tempKey = `__NEW__${Date.now()}`;
    middle_lab[tempKey] = [];
    this.setData({ middle_lab, editingLabelKey: tempKey, labelNameInput: '' }, () => {
      this.updateLabKeys();
      // 注意：未确认标签名前不重建规格，避免空值导致组合被清空
    });
  },

  // 删除标签
  onDeleteSpecificationLabel(e) {
    const { label } = e.currentTarget.dataset;
    const middle_lab = { ...this.data.middle_lab };
    delete middle_lab[label];
    this.setData({ middle_lab }, () => {
      this.updateLabKeys();
      this.updateSpecificationsFromLabels();
    });
  },

  // 标签值输入缓存
  onSpecificationValueInput(e) {
    const { label } = e.currentTarget.dataset;
    const value = e.detail.value;
    const inputValues = { ...(this.data.inputValues || {}) };
    inputValues[label] = value;
    this.setData({ inputValues });
  },

  // 添加标签值
  onAddSpecificationValue(e) {
    const { label } = e.currentTarget.dataset;
    const middle_lab = { ...this.data.middle_lab };
    const iv = this.data.inputValues || {};
    const v = (iv[label] || '').trim();
    if (!v) return;
    middle_lab[label] = middle_lab[label] || [];
     // 同标签内禁止重复值（按去空格后的文本比对）
     const existingNormalized = (middle_lab[label] || []).map(x => (typeof x === 'string' ? x.trim() : x));
     if (existingNormalized.includes(v)) {
       wx.showToast({ title: '该值已存在', icon: 'none' });
       return;
     }
     if (middle_lab[label].length >= 8) {
      wx.showToast({ title: '最多8个值', icon: 'none' });
      return;
    }
    middle_lab[label].push(v);
    iv[label] = '';
    this.setData({ middle_lab, inputValues: iv }, () => {
      this.updateLabKeys();
      this.updateSpecificationsFromLabels();
    });
  },

  // 删除标签值
  onDeleteSpecificationValue(e) {
    const { label, index } = e.currentTarget.dataset;
    const middle_lab = { ...this.data.middle_lab };
    (middle_lab[label] || []).splice(index, 1);
    this.setData({ middle_lab }, () => {
      this.updateSpecificationsFromLabels();
    });
  },

  // 根据 middle_lab 重建规格组合（简单笛卡尔积占位）
  updateSpecificationsFromLabels() {
    const middle_lab = this.data.middle_lab || {};
    const labels = Object.keys(middle_lab);
    if (!labels.length) {
      this.setData({ specifications: [] });
      return;
    }
    const valuesArrays = labels.map(l => middle_lab[l] || []);
    // 生成笛卡尔积组合
    const cartesian = (arrs) => arrs.reduce((a, b) => a.flatMap(d => b.map(e => [...d, e])), [[]]);
    const combos = cartesian(valuesArrays);

    const specifications = combos.map(combo => {
      const obj = { temfileUrl: '', price1: '', price: '', inventory: '0', default: false };
      labels.forEach((l, i) => { obj[l] = combo[i]; });
      return obj;
    });
    this.setData({ specifications });
  },
  // 匹配旧数据：占位实现，优先按 specificationId 保留图片与价格等（并打印每条规格与匹配结果）
  onMatchOldData() {
    const srcSpecs = Array.isArray((this.data.sourceData || {}).specifications) ? (this.data.sourceData || {}).specifications : [];
    const idIndex = new Map();
    srcSpecs.forEach(s => {
      if (s.specificationId || s.id) {
        idIndex.set(String(s.specificationId || s.id), s);
      }
    });

    const matchLogs = [];
    const excludeFieldsNow = ['temfileUrl','price1','price','inventory','default','specificationId','id'];
    const excludeFieldsOld = ['imageUrl','temfileUrl','price','price1','inventory','default','id','specificationId'];

    const updated = (this.data.specifications || []).map((spec, idx) => {
      const valueKeys = Object.keys(spec).filter(k => !excludeFieldsNow.includes(k)).sort();
      const specView = {};
      valueKeys.forEach(k => { specView[k] = spec[k]; });

      // 若当前组合含有旧的 specificationId，则直接复用旧数据
      const curIdKeyRaw = (spec.specificationId != null ? spec.specificationId : spec.id);
      const curIdKey = curIdKeyRaw != null ? String(curIdKeyRaw) : '';
      if (curIdKey && idIndex.has(curIdKey)) {
        const old = idIndex.get(curIdKey);
        matchLogs.push({ index: idx, spec: specView, result: 'byId', matchedId: curIdKey });
        const localOldTp = (app && app.globalData && app.globalData.tempMedia && old.imageUrl) ? (app.globalData.tempMedia[old.imageUrl] || '') : '';
        console.log('localOldTp:',localOldTp);
        console.log('spec.temfileUrl:',spec.temfileUrl);
        return {
          ...spec,
          specificationId: (old.specificationId != null ? old.specificationId : (old.id != null ? old.id : spec.specificationId)),
          id: (old.id != null ? old.id : (old.specificationId != null ? old.specificationId : spec.id)),
          // 匹配旧数据：优先本地映射，否则保留现有路径（不主动清空）
          temfileUrl: localOldTp || spec.temfileUrl,
          price1: (old.price1 != null ? old.price1 : spec.price1),
          price: (old.price != null ? old.price : spec.price),
          inventory: (old.inventory != null ? String(old.inventory) : spec.inventory),
          default: !!old.default
        };
      }

      // 简单值匹配：若 src 中存在完全相同值集合（不比对标签名，只比对值集合），则复用其数据
      const valuesNow = valueKeys.map(k => spec[k]).sort().join('|');
      let matched = null;
      for (const old of srcSpecs) {
        const valuesOld = Object.keys(old).filter(k => !excludeFieldsOld.includes(k)).map(k => old[k]).sort().join('|');
        if (valuesOld === valuesNow) { matched = old; break; }
      }
      if (matched) {
        matchLogs.push({ index: idx, spec: specView, result: 'byValues', matchedId: String(matched.specificationId || matched.id || '') });
        const localOldTp = (app && app.globalData && app.globalData.tempMedia && matched.imageUrl) ? (app.globalData.tempMedia[matched.imageUrl] || '') : '';
        return {
          ...spec,
          specificationId: (matched.specificationId != null ? matched.specificationId : (matched.id != null ? matched.id : spec.specificationId)),
          id: (matched.id != null ? matched.id : (matched.specificationId != null ? matched.specificationId : spec.id)),
          // 匹配旧数据：优先本地映射，否则保留现有路径（不主动清空）
          temfileUrl: localOldTp || spec.temfileUrl,
          price1: (matched.price1 != null ? matched.price1 : spec.price1),
          price: (matched.price != null ? matched.price : spec.price),
          inventory: (matched.inventory != null ? String(matched.inventory) : spec.inventory),
          default: !!matched.default
        };
      }

      matchLogs.push({ index: idx, spec: specView, result: 'none', matchedId: '' });
      return spec;
    });

    // 打印日志：每条规格与匹配结果
    console.log('匹配旧数据：规格总数', matchLogs.length);
    matchLogs.forEach(log => {
      console.log(`spec #${log.index}`, log.spec, `result=${log.result}`, log.matchedId ? `matchedId=${log.matchedId}` : 'matchedId=');
    });

    this.setData({ specifications: updated });
    wx.showToast({ title: '已尝试匹配旧数据', icon: 'none' });
  },

  // ===== 规格字段输入（占位） =====
  onPriceInput(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    const specifications = [...this.data.specifications];
    
    // 验证价格必须大于0.01
    if (value && parseFloat(value) <= 0.01) {
      wx.showToast({
        title: '价格必须大于0.01',
        icon: 'none'
      });
    }
    
    specifications[index].price = value;
    this.setData({ specifications });
  },
  onprice1Input(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    const specifications = [...this.data.specifications];
    
    // 原价可以为空，但如果有值，验证必须大于0.01
    if (value && parseFloat(value) <= 0.01) {
      wx.showToast({
        title: '原价必须大于0.01',
        icon: 'none'
      });
    }
    
    specifications[index].price1 = value;
    this.setData({ specifications });
  },
  onInventoryInput(e) {
    const { index } = e.currentTarget.dataset;
    const specifications = [...this.data.specifications];
    specifications[index].inventory = e.detail.value;
    this.setData({ specifications });
  },
  onSetdefault(e) {
    const { index } = e.currentTarget.dataset;
    const specifications = [...this.data.specifications];
    specifications.forEach((s, i) => { s.default = (i === index); });
    this.setData({ specifications });
  },

  // ===== 视频与说明 =====
  onAddVideo() {
    const that = this;
    wx.chooseVideo({
      sourceType: ['album', 'camera'],
      maxDuration: 60,
      success(res) {
        that.setData({
          videoUrl: res.tempFilePath
        });
      }
    })
  },
  onDeleteVideo() {
     this.setData({
       videoUrl: ''
     })
   },
   // 页面卸载时清理临时文件及映射（替代 App.onHide 清理）
   onUnload() {
     const app = getApp();
     try {
       const files = app.globalData.tempFiles || [];
       if (files.length) {
         const fs = wx.getFileSystemManager();
         files.forEach(p => { try { fs.unlinkSync(p); } catch (e) {} });
         app.globalData.tempFiles = [];
       }
     } catch (e) {}
     app.globalData.tempMedia = {};
   },
   onDescriptionInput(e) { this.setData({ description: e.detail.value }); },
  onAfterSalesDaysInput(e) { this.setData({ afterSalesDays: e.detail.value }); },
  checkProductName() {
    const productName = this.data.productName;

    // 基本校验
    if (!productName || productName.trim() === '') {
      wx.showToast({ title: '请输入商品名称', icon: 'none' });
      return;
    }
    if (productName.length < 2 || productName.length > 50) {
      wx.showToast({ title: '商品名称长度必须在2-50个字符之间', icon: 'none' });
      return;
    }

    wx.showLoading({
      title: '检查中...',
      mask: true // 显示遮罩，防止用户操作
    });
    const app = getApp();

    // 使用Promise链确保执行顺序
    new Promise((resolve, reject) => {
      // 请求主服务器与编辑页一致
      app.request({
        url: `${app.globalData.baseUrl}/product/checkName`,
        method: 'POST',
        data: { productName }
      })
      .then(res => resolve(res))
      .catch(err => reject(err));
    })
    .then((res) => {
      console.log('检查重名响应:', res);
      if (!res) {
        return Promise.reject(new Error('服务器响应异常'));
      }
      // 兼容不同响应格式
      let responseCode;
      if (res.data && res.data.code !== undefined) {
        responseCode = res.data.code;
      } else if (res.code !== undefined) {
        responseCode = res.code;
      } else {
        return Promise.reject(new Error('服务器返回数据格式错误'));
      }

      // 根据响应码返回对应的提示信息
      if (responseCode === 200) {
        return Promise.resolve({ title: '商品名称可用', icon: 'success' });
      } else if (responseCode === 400) {
        return Promise.resolve({ title: '商品名称已存在', icon: 'none' });
      } else {
        return Promise.reject(new Error('检查失败，请重试'));
      }
    })
    .catch((err) => {
      console.error('检查商品名称失败:', err);
      // 返回错误提示信息
      return Promise.resolve({ 
        title: err.message || '网络请求失败，请检查网络连接', 
        icon: 'none' 
      });
    })
    .then((toastConfig) => {
      // 先关闭加载提示
      wx.hideLoading();
      
      // 然后显示提示信息，设置duration为2秒
      return new Promise((resolve) => {
        wx.showToast({
          ...toastConfig,
          duration: 2000, // 显示2秒
          complete: () => {
            // 提示信息显示完成后调用resolve
            setTimeout(resolve, 2000);
          }
        });
      });
    })
    .then(() => {
      // 所有操作完成
      console.log('检查重名操作完成');
    });
  },

  // ===== 详情图片：排序与新增放最后 =====
  onAddDetailImage() {
    wx.chooseImage({ count: 1 }).then(res => {
      const temp = res.tempFilePaths[0];
      const keysExisting = Object.keys(this.data.detailImages || {});
      const maxKey = keysExisting.filter(k => /^\d+$/.test(k)).reduce((m, k) => Math.max(m, Number(k)), -1);
      const newKey = String(maxKey + 1);
      const detailImages = { ...this.data.detailImages, [newKey]: { url: temp, mediaId: -1 } };
      // 保持当前排序不变，仅将新图片追加到末尾
      const imageOrder = [...(this.data.imageOrder || []), newKey];
      this.setData({ detailImages, imageOrder });
    });
  },
  onDeleteDetailImage(e) {
    const { key } = e.currentTarget.dataset;
    const detailImages = { ...this.data.detailImages };
    delete detailImages[key];
    // 仅从当前顺序移除被删除的图片，保留其余顺序
    const imageOrder = (this.data.imageOrder || []).filter(k => k !== key);
    this.setData({ detailImages, imageOrder });
  },
  onMoveImageUp(e) {
    const { key } = e.currentTarget.dataset;
    const arr = [...this.data.imageOrder];
    const idx = arr.indexOf(key);
    if (idx === -1 || arr.length === 0) return;
    if (idx === 0) {
      // 首图上移：变为最后一张，其他图片sortindex-1
      const rotated = arr.slice(1);
      rotated.push(key);
      this.setData({ imageOrder: rotated });
    } else {
      [arr[idx - 1], arr[idx]] = [arr[idx], arr[idx - 1]];
      this.setData({ imageOrder: arr });
    }
  },
  onMoveImageDown(e) {
    const { key } = e.currentTarget.dataset;
    const arr = [...this.data.imageOrder];
    const idx = arr.indexOf(key);
    if (idx === -1 || arr.length === 0) return;
    if (idx === arr.length - 1) {
      // 最后一张下移：变为首图，其他图片sortindex+1
      const rotated = [key, ...arr.slice(0, arr.length - 1)];
      this.setData({ imageOrder: rotated });
    } else {
      [arr[idx + 1], arr[idx]] = [arr[idx], arr[idx + 1]];
      this.setData({ imageOrder: arr });
    }
  },

  // 预览（复用编辑页行为）
  onPreview() {
    // 规格必填校验：价格、原价、图片、库存均不可为空
    const specs = Array.isArray(this.data.specifications) ? this.data.specifications : [];
    const isEmpty = (v) => v === undefined || v === null || (typeof v === 'string' && v.trim() === '');
    for (let i = 0; i < specs.length; i++) {
      const s = specs[i] || {};
      if (isEmpty(s.price)) { wx.showToast({ title: `第${i + 1}条规格的价格不能为空`, icon: 'none' }); return; }
      if (isEmpty(s.price1)) { wx.showToast({ title: `第${i + 1}条规格的原价不能为空`, icon: 'none' }); return; }
      const img = (s.temfileUrl || '').trim();
      if (!img) { wx.showToast({ title: `第${i + 1}条规格的图片不能为空`, icon: 'none' }); return; }
      if (isEmpty(s.inventory)) { wx.showToast({ title: `第${i + 1}条规格的库存不能为空`, icon: 'none' }); return; }
    }
    // Build preview-friendly detailImages map based on current imageOrder
    const order = Array.isArray(this.data.imageOrder) ? this.data.imageOrder : Object.keys(this.data.detailImages || {});
    const previewDetailImages = {};
    order.forEach((key, idx) => {
      const item = (this.data.detailImages && this.data.detailImages[key]) || {};
      const inferredMediaId = (item.mediaId !== undefined) ? item.mediaId : (/^\d+$/.test(key) ? Number(key) : -1);
      previewDetailImages[String(idx)] = {
        url: item.url || '',
        mediaId: inferredMediaId
      };
    });

    // 处理规格数据，将价格和原价转换为数字类型
    const processedSpecifications = (this.data.specifications || []).map(spec => {
      return {
        ...spec,
        // 将价格和原价从字符串转换为数字类型
        price: spec.price !== '' ? Number(spec.price) : '',
        price1: spec.price1 !== '' ? Number(spec.price1) : '',
        // 确保库存也转换为数字
        inventory: spec.inventory !== '' ? Number(spec.inventory) : ''
      };
    });

    const payload = {
      productName: this.data.productName,
      productType: this.data.productType,
      detailType: this.data.detailType,
      middle_lab: this.data.middle_lab,
      labKeys: this.data.labKeys,
      specifications: processedSpecifications,
      afterSalesDays: this.data.afterSalesDays,
      videoUrl: this.data.videoUrl,
      videoChanged: ((this.data.originalVideoLocalUrl || '') !== (this.data.videoUrl || '')),
      detailImages: previewDetailImages,
      sortedDetailImageKeys: Object.keys(previewDetailImages),
      description: this.data.description
    };
    // 添加productDetailSnapshotId到URL参数中
    wx.navigateTo({
      url: '/pages/sell/product-detail/index?data=' + JSON.stringify(payload) + '&changed=true&productDetailSnapshotId=' + encodeURIComponent(this.data.productDetailSnapshotId)
    });
  },


  // 其他占位输入处理
  onProductNameInput(e) { this.setData({ productName: e.detail.value }); },
  onProductTypeChange(e) {
    const index = e.detail.value;
    const productType = this.data.productTypes[index];
    this.setData({ 
      productType, 
      productTypeIndex: index 
    });
  },
  // 商品详情类型选择变化
  onDetailTypeChange(e) {
    const index = e.detail.value;
    const detailType = this.data.detailTypes[index];
    this.setData({ 
      detailType, 
      detailTypeIndex: index 
    });
  },

  // 规格图片添加/删除（占位）
  onAddSpecificationImage(e) {
    const { index } = e.currentTarget.dataset;
    wx.chooseImage({ count: 1 }).then(res => {
      const path = res.tempFilePaths[0];
      const specs = [...this.data.specifications];
      specs[index].temfileUrl = path;
      // 标记该规格图片已更改，后端据此处理更新
      specs[index].imageUrl = 'changed';
      this.setData({ specifications: specs });
    });
  },
  onDeleteSpecificationImage(e) {
    const { index } = e.currentTarget.dataset;
    const specs = [...this.data.specifications];
    specs[index].temfileUrl = '';
    // 删除也视为更改，标记为 changed
    specs[index].imageUrl = 'changed';
    this.setData({ specifications: specs });
  },

  // 编辑标签名输入
  onLabelNameInput(e) {
    const v = (e.detail.value || '').trim();
    this.setData({ labelNameInput: v });
  },
  // 确认新标签名（重命名临时键），并重建规格组合
  onConfirmNewLabel(e) {
    const tempKey = e.currentTarget.dataset.temp;
    const name = (this.data.labelNameInput || '').trim();
    if (!name) {
      wx.showToast({ title: '请输入标签名', icon: 'none' });
      return;
    }
    const middle_lab = { ...this.data.middle_lab };
    // 重名校验（允许与自身临时键相同，不允许与现有真实键重复）
    if (middle_lab[name] && name !== tempKey) {
      wx.showToast({ title: '标签名已存在', icon: 'none' });
      return;
    }
    // 执行重命名
    middle_lab[name] = middle_lab[tempKey] || [];
    delete middle_lab[tempKey];
    this.setData({ middle_lab, editingLabelKey: '', labelNameInput: '' }, () => {
      this.updateLabKeys();
      this.updateSpecificationsFromLabels();
    });
  },
  // 取消编辑标签名（移除临时键）
  onCancelNewLabel(e) {
    const tempKey = e.currentTarget.dataset.temp;
    const middle_lab = { ...this.data.middle_lab };
    if (middle_lab[tempKey]) {
      delete middle_lab[tempKey];
    }
    this.setData({ middle_lab, editingLabelKey: '', labelNameInput: '' }, () => {
      this.updateLabKeys();
      // 不重建规格，因实际标签集未变化
    });
  },
  // 图片预览复用
  onPreviewImage(e) {
    const url = e.currentTarget.dataset.image;
    wx.previewImage({ urls: [url] });
  },

  // 加载媒体资源到临时路径
  loadMediaResources() {
    const specs = [...this.data.specifications];
    const specTasks = specs.map((s, i) => {
      const url = s.temfileUrl || '';
      if (url && !/^wxfile:\/\//.test(url)) {
        return mediaRequest.requestMediaResource(url)
          .then(tp => { specs[i].temfileUrl = tp || url; })
          .catch(() => {});
      }
      return Promise.resolve();
    });

    const detailImages = { ...this.data.detailImages };
    const keys = Object.keys(detailImages);
    const detailTasks = keys.map(k => {
      const url = (detailImages[k] && detailImages[k].url) || '';
      if (url && !/^wxfile:\/\//.test(url)) {
        return mediaRequest.requestMediaResource(url)
          .then(tp => { detailImages[k] = { ...(detailImages[k] || {}), url: tp || url }; })
          .catch(() => {});
      }
      return Promise.resolve();
    });

    const videoUrl = this.data.videoUrl || '';
    const videoTask = (videoUrl && !/^wxfile:\/\//.test(videoUrl))
      ? mediaRequest.requestMediaResource(videoUrl)
          .then(tp => {
            const localVideo = tp || videoUrl;
            this.setData({
              videoUrl: localVideo,
              originalVideoLocalUrl: this.data.originalVideoLocalUrl || localVideo
            });
          })
          .catch(() => {})
      : Promise.resolve();

    Promise.all([...specTasks, ...detailTasks, videoTask])
      .then(() => {
        this.setData({ specifications: specs, detailImages });
      })
      .catch(() => {
        this.setData({ specifications: specs, detailImages });
      });
  }
});
