// 商品编辑页面
const mediaRequest = require('../../../utils/mediaRequest');
const imageConverter = require('../../../utils/imageConverter');
const app = getApp();

Page({
  data: {
    productId: '', // 商品ID，空表示创建新品
    productName: '',
    productType: '咸水', // 默认咸水
    productTypeIndex: 0, // 默认索引0
    productTypes: ['咸水', '淡水'],
    // 商品详情类型
    detailType: '活鲜', // 默认活鲜
    detailTypeIndex: 0, // 默认索引0
    detailTypes: ['活鲜', '冰鲜', '冻品', '干货', '幼苗', '即食产品', '水产设备'],
    middle_lab: {
      '毛重': ['500g']
    },
    labKeys: ['毛重'], // 存储middle_lab的键名数组
    specifications: [{
      temfileUrl: '',
      '毛重': '500g',
      price1: '', // 这里是原价
      price: '',
      inventory: '0', // 库存数量
      default: true
    }],
    afterSalesDays: 0,
    detailImages: {},
    sortedDetailImageKeys: [],
    videoUrl: '',
    // 标记视频是否更改
    videoChanged: false,
    description: '',
    productStatus: '', // 商品状态
    showAuditButtons: false // 是否显示审核按钮
  },
  onLoad: function() {
    console.log('onload begin');
  },
  // 页面显示
  onShow: function() {
    console.log('onshow begin');
    // 获取当前页面栈，尝试从页面实例获取options
    const pages = getCurrentPages();
    const currentPage = pages[pages.length - 1];
    const pageOptions = currentPage.options || {};
    console.log('获取到的页面参数:', pageOptions);
    
    // 存储页面参数
    this._options = pageOptions;
    
    // 接收从上一个页面传递过来的productId
    if (pageOptions && (pageOptions.productId || pageOptions.id)) {
      const productId = pageOptions.productId || pageOptions.id;
      console.log('productId:',productId);
      this.setData({
        productId: productId
      });
      // 请求商品详情数据
      this.getProductDetail(productId);
    }
  },
  
  // 获取商品详情
  getProductDetail: function(productId) {
    const app = getApp();
    
    // 安全检查：确保roleData存在
    if (!app || !app.globalData || !app.globalData.roleData) {
      wx.showToast({ title: '获取角色信息失败', icon: 'error' });
      return;
    }
    
    const accessToken = app.globalData.roleData.accessToken;
    
    wx.showLoading({ title: '加载中' });
    
    // 调用商品详情接口
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/detail`,
      method: 'POST',
      data: {
        productId: productId
      },
      header: {
        'Authorization': `Bearer ${accessToken}`,
        'Content-Type': 'application/json'
      }
    }).then(res => {
      // 检查响应是否存在且有效
      if (!res || !res.data) {
        wx.showToast({ title: '服务器响应异常', icon: 'error' });
        return;
      }
      
      // 检查响应数据中code是否存在
      if (res.data.code === undefined) {
        wx.showToast({ title: '服务器返回数据格式错误', icon: 'error' });
        return;
      }
      
      // 对于401错误，不在这里处理，让全局的401处理机制生效
      if (res.statusCode === 401) {
        return;
      }
      
      if (res.data.code === 200 && res.data.data) {
        console.log('res.data.data：',res.data.data);
        const productData = res.data.data;
        // 处理middle_lab数据
        const middle_lab = productData.middle_lab || {};
        const labKeys = Object.keys(middle_lab);
        
        // 处理specifications数据
        let specifications = [];
        if (productData.specifications && Array.isArray(productData.specifications)) {
          specifications = productData.specifications.map(spec => ({
            ...spec,
            // 确保有默认值
            temfileUrl: spec.imageUrl || '',
            price1: spec.price1 || '', // 原价
            price: spec.price || '', // 现价
            inventory: spec.inventory || '0',
            default: spec.default || false
          }));
        }
        
        // 收集所有媒体资源URL
        const mediaUrls = [];
        // 直接使用后端返回的map格式detailImages
        let detailImages = {};
          if (typeof productData.detailImages === 'object' && productData.detailImages !== null) {
            detailImages = productData.detailImages;
          }
          
          // 获取所有键，不进行排序
          const sortedDetailImageKeys = Object.keys(detailImages);
          const videoUrl = productData.videoUrl || '';
          
          // 收集规格图片URL
          specifications.forEach(spec => {
            if (spec.imageUrl && typeof spec.imageUrl === 'string') {
              mediaUrls.push(spec.imageUrl);
            }
          });
          
          // 将详情图片URL添加到媒体资源列表（读取对象的url字段）
          Object.values(detailImages).forEach(value => {
            const url = (value && typeof value === 'object' && value !== null)
              ? value.url
              : (typeof value === 'string' ? value : '');
            if (url) {
              const s = String(url).trim();
              const match = s.match(/https?:\/\/[^`\s]+/);
              const cleanUrl = match ? match[0] : s.replace(/[`"]/g, '');
              mediaUrls.push(cleanUrl);
            }
          });
          
          // 将视频URL添加到媒体资源列表
          if (videoUrl) {
            mediaUrls.push(videoUrl);
          }
          
          // 获取商品状态
          const productStatus = productData.productStatus || '';
          // 判断是否显示审核按钮：运维角色且商品状态为审核中
          const showAuditButtons = app.globalData.roleData.roleType === '运维' && productStatus === '审核中';
          
          // 1. 先显示基本信息和审核按钮，不等待媒体资源
          this.setData({
            productName: productData.productName || '',
            productType: productData.productType || '咸水',
            productTypeIndex: productData.productType === '淡水' ? 1 : 0,
            detailType: productData.detailType || '活鲜',
            detailTypeIndex: productData.detailType ? this.data.detailTypes.indexOf(productData.detailType) : 0,
            middle_lab: middle_lab,
            labKeys: labKeys,
            specifications: specifications,
            detailImages: detailImages,
            sortedDetailImageKeys: sortedDetailImageKeys,
            videoUrl: videoUrl,
            videoChanged: !!videoUrl,
            description: productData.description || '',
            afterSalesDays: productData.afterSalesDays || 0,
            productStatus: productStatus,
            showAuditButtons: showAuditButtons
          });
          
          // 隐藏加载提示，显示媒体加载中
          wx.hideLoading();
          if (mediaUrls.length > 0) {
            wx.showToast({
              title: '媒体加载中',
              icon: 'loading',
              duration: 0, // 持续显示
              mask: false
            });
          }
          
          // 2. 异步加载媒体资源
          if (mediaUrls.length > 0) {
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
                    const s = String(rawUrl).trim();
                    const match = s.match(/https?:\/\/[^`\s]+/);
                    const cleanUrl = match ? match[0] : s.replace(/[`"]/g, '');
                    processedDetailImages[key] = { ...current, url: (urlMap[cleanUrl] || cleanUrl) };
                  }
                });
                
                // 处理视频URL
                const processedVideoUrl = urlMap[videoUrl] || videoUrl;
                
                // 处理规格图片
                const processedSpecifications = specifications.map(spec => ({
                  ...spec,
                  temfileUrl: spec.imageUrl ? (urlMap[spec.imageUrl] || spec.imageUrl) : ''
                }));
                
                // 更新媒体资源数据
                this.setData({
                  specifications: processedSpecifications,
                  detailImages: processedDetailImages,
                  videoUrl: processedVideoUrl
                });
              })
              .catch(error => {
                console.error('请求媒体资源失败:', error);
                // 隐藏媒体加载提示
                wx.hideToast();
                
                // 失败时使用原始URL，确保规格图片显示
                const fallbackSpecifications = specifications.map(spec => ({
                  ...spec,
                  temfileUrl: spec.imageUrl || ''
                }));
                
                // 更新失败状态
                this.setData({
                  specifications: fallbackSpecifications
                });
              });
          } else {
            // 没有媒体资源需要处理，直接隐藏加载提示
            wx.hideLoading();
          }
        } else {
          wx.showToast({ title: '获取商品详情失败', icon: 'error' });
        }
        wx.hideLoading();
      }).catch(err => {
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
      });
  },
      
  
  // 审核通过商品
  onApproveProduct: function() {
    const app = getApp();
    const accessToken = app.globalData.roleData.accessToken;
    const productId = this.data.productId;
    
    wx.showLoading({ title: '审核中' });
    
    app.request({
      url: `${app.globalData.baseUrl || ''}/product/audit`,
      method: 'POST',
      data: {
        productId: productId,
        auditStatus: '通过'
      },
      header: {
        'Authorization': `Bearer ${accessToken}`,
        'Content-Type': 'application/json'
      }
    }).then(res => {
      console.log('res:',res);
      if (res && res.data) {
        if (res.data.code === 200) {
          wx.showToast({ title: '审核通过', icon: 'success' });
          // 返回上一页，并在上一页的onShow中触发刷新
          setTimeout(() => {
            wx.navigateBack();
          }, 800);
        } else if (res.data.code === 400) {
          // 异常情况：服务端判定为不通过
          wx.showToast({ title: '审核未通过', icon: 'none' });
          // 可选：停留在当前页以便继续编辑
        } else if (res.statusCode === 400 && res.data.error) {
          // 审核通过流程的badRequest（HTTP 400）：显示后端错误信息
          wx.showToast({ title: res.data.error, icon: 'error' });
        } else {
          wx.showToast({ title: '审核操作失败', icon: 'error' });
        }
      } else {
        wx.showToast({ title: '服务器响应异常', icon: 'error' });
      }
    }).catch(err => {
      console.error('审核通过失败:', err);
      wx.showToast({ title: '网络请求失败', icon: 'error' });
    }).finally(() => {
      wx.hideLoading();
    });
  },
  
  // 审核不通过商品
  onRejectProduct: function() {
    const app = getApp();
    const accessToken = app.globalData.roleData.accessToken;
    const productId = this.data.productId;
    
    wx.showModal({
      title: '审核不通过',
      content: '确定要将该商品审核不通过吗？',
      success: (res) => {
        console.log('res:',res);
        if (res.confirm) {
          wx.showLoading({ title: '处理中' });
          
          app.request({
            url: `${app.globalData.baseUrl || ''}/product/audit`,
            method: 'POST',
            data: {
              productId: productId,
              auditStatus: '不通过'
            },
            header: {
              'Authorization': `Bearer ${accessToken}`,
              'Content-Type': 'application/json'
            }
          }).then(res => {
            if (res && res.data) {
              if (res.data.code === 400) {
                // 与服务端返回保持一致：不通过返回code=400（HTTP 200）
                wx.showToast({ title: '商品修改中', icon: 'none' });
                this.getProductDetail(productId);
              } else if (res.data.code === 200) {
                // 兼容性处理：若后端返回200，也视为成功
                wx.showToast({ title: '已标记为不通过', icon: 'none' });
                this.getProductDetail(productId);
              } else if (res.statusCode === 400 && res.data.error) {
                // 审核失败（HTTP 400），显示后端错误信息
                wx.showToast({ title: res.data.error, icon: 'error' });
              } else {
                wx.showToast({ title: '操作失败', icon: 'error' });
              }
            } else {
              wx.showToast({ title: '服务器响应异常', icon: 'error' });
            }
          }).catch(err => {
            console.error('审核不通过失败:', err);
            wx.showToast({ title: '网络请求失败', icon: 'error' });
          }).finally(() => {
            wx.hideLoading();
          });
        }
      }
    });
  },
  
  // 审核按钮（与WXML绑定名对齐）
  onPass: function() { this.onApproveProduct(); },
  onReject: function() { this.onRejectProduct(); },
  // 导航返回
  onNavigateBack() {
    wx.navigateBack();
  },
  
  // 图片预览
  onPreviewImage(e) {
    const imageUrl = e.currentTarget.dataset.image;
    const index = e.currentTarget.dataset.index;
    
    // 如果是详情图片，使用detailImages数组作为预览列表
    if (typeof index === 'number') {
      const urls = (this.data.sortedDetailImageKeys || []).map(k => (this.data.detailImages[k] && this.data.detailImages[k].url) || '');
      wx.previewImage({
        current: imageUrl,
        urls: urls,
        success: () => {
          console.log('图片预览成功');
        },
        fail: (error) => {
          console.error('图片预览失败:', error);
        }
      });
    } else {
      // 如果是规格图片，单独预览
      wx.previewImage({
        current: imageUrl,
        urls: [imageUrl],
        success: () => {
          console.log('规格图片预览成功');
        },
        fail: (error) => {
          console.error('规格图片预览失败:', error);
        }
      });
    }
  },

  // 更新labKeys数组
  updateLabKeys() {
    const labKeys = Object.keys(this.data.middle_lab);
    this.setData({ labKeys });
  },

  // 商品名称输入
  onProductNameInput(e) {
    this.setData({
      productName: e.detail.value
    });
  },

  // 产品类型选择
  onProductTypeChange(e) {
    // 对于picker组件，e.detail.value返回的是索引，需要从range数组中获取对应的值
    const index = e.detail.value;
    const productType = this.data.productTypes[index];
    this.setData({
      productType: productType,
      productTypeIndex: index
    });
  },
  
  // 商品详情类型选择
  onDetailTypeChange(e) {
    // 对于picker组件，e.detail.value返回的是索引，需要从range数组中获取对应的值
    const index = e.detail.value;
    const detailType = this.data.detailTypes[index];
    this.setData({
      detailType: detailType,
      detailTypeIndex: index
    });
  },

  // 检查商品名称是否重复
  checkProductName() {
    const productName = this.data.productName;
    
    // 检查商品名称是否为空
    if (!productName || productName.trim() === '') {
      wx.showToast({
        title: '请输入商品名称',
        icon: 'none'
      });
      return;
    }
    
    // 检查商品名称长度是否符合要求（从后端验证规则看，需要2-50个字符）
    if (productName.length < 2 || productName.length > 50) {
      wx.showToast({
        title: '商品名称长度必须在2-50个字符之间',
        icon: 'none'
      });
      return;
    }
    
    wx.showLoading({
      title: '检查中...',
      mask: true // 显示遮罩，防止用户操作
    });
    
    const app = getApp();
    
    // 使用Promise链确保执行顺序
    new Promise((resolve, reject) => {
      // 调用后端检查重名接口
      app.request({
        url: `${app.globalData.baseUrl}/product/checkName`,
        method: 'POST',
        data: {
          productName: productName
        }
      })
      .then(res => resolve(res))
      .catch(err => reject(err));
    })
    .then((res) => {
      console.log('检查重名响应:', res);
      // 检查响应是否存在
      if (!res) {
        return Promise.reject(new Error('服务器响应异常'));
      }
      
      // 处理可能的响应格式
      let responseCode;
      // 优先检查res.data.code
      if (res.data && res.data.code !== undefined) {
        responseCode = res.data.code;
      } 
      // 其次检查res.code
      else if (res.code !== undefined) {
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

  // 添加规格标签
  onAddSpecificationLabel() {
    const middle_lab = this.data.middle_lab;
    const labCount = Object.keys(middle_lab).length;
    
    if (labCount >= 5) {
      wx.showToast({
        title: '最多添加5个规格标签',
        icon: 'none'
      });
      return;
    }

    // 显示输入框让用户自定义标签名
    wx.showModal({
      title: '添加规格标签',
      content: '',
      editable: true,
      placeholderText: '例如：产地、尺寸等',
      success: (res) => {
        if (res.confirm && res.content) {
          const newLabName = res.content.trim();
          
          // 检查标签名是否已存在
          if (middle_lab[newLabName]) {
            wx.showToast({
              title: '该标签已存在',
              icon: 'none'
            });
            return;
          }
          
          // 检查标签名长度（最多10个汉字）
          if (newLabName.length > 10) {
            wx.showToast({
              title: '标签名最多10个字符',
              icon: 'none'
            });
            return;
          }
          
          // 添加新标签
          middle_lab[newLabName] = [];
          
          this.setData({ middle_lab });
          this.updateLabKeys(); // 更新labKeys数组
        }
      }
    });
  },

  // 规格值输入
  onSpecificationValueInput(e) {
    const { label } = e.currentTarget.dataset;
    const value = e.detail.value;
    // 使用一个统一的对象存储所有标签的输入值
    const inputValues = this.data.inputValues || {};
    inputValues[label] = value;
    this.setData({ inputValues });
  },

  // 添加规格值
  onAddSpecificationValue(e) {
    const { label } = e.currentTarget.dataset;
    const inputValues = this.data.inputValues || {};
    const value = inputValues[label]?.trim() || '';
    const middle_lab = this.data.middle_lab;

    if (!value) {
      wx.showToast({
        title: '请输入规格值',
        icon: 'none'
      });
      return;
    }

    // 检查值长度
    if (value.length > 10) {
      wx.showToast({
        title: '规格值最多10个汉字',
        icon: 'none'
      });
      return;
    }

    // 检查是否已存在
    if (middle_lab[label].includes(value)) {
      wx.showToast({
        title: '该规格值已存在',
        icon: 'none'
      });
      return;
    }

    // 检查数量限制
    if (middle_lab[label].length >= 8) {
      wx.showToast({
        title: '每个标签最多8个值',
        icon: 'none'
      });
      return;
    }

    // 添加新值
    middle_lab[label].push(value);
    
    // 清空输入值
    inputValues[label] = '';
    
    this.setData({ 
      middle_lab,
      inputValues
    });
    
    // 更新规格明细
    this.updateSpecifications();
  },

  // 删除规格标签
  onDeleteSpecificationLabel(e) {
    const { label } = e.currentTarget.dataset;
    const middle_lab = this.data.middle_lab;
    
    // 至少保留一个标签
    if (Object.keys(middle_lab).length <= 1) {
      wx.showToast({
        title: '至少保留一个规格标签',
        icon: 'none'
      });
      return;
    }

    // 删除标签
    delete middle_lab[label];
    
    this.setData({ middle_lab });
    this.updateLabKeys(); // 更新labKeys数组
    // 更新规格明细
    this.updateSpecifications();
  },

  // 删除规格值
  onDeleteSpecificationValue(e) {
    const { label, index } = e.currentTarget.dataset;
    const middle_lab = this.data.middle_lab;
    
    // 删除值
    middle_lab[label].splice(index, 1);
    
    this.setData({ middle_lab });
    // 更新规格明细
    this.updateSpecifications();
  },

  // 更新规格明细
  updateSpecifications() {
    const middle_lab = this.data.middle_lab;
    const labels = Object.keys(middle_lab);
    
    // 生成所有可能的组合
    let combinations = this.generateCombinations(middle_lab, labels);
    
    // 转换为规格明细格式
    const specifications = combinations.map((combination, index) => {
      const spec = {
        temfileUrl: '',
        price: '',
        price1: '',
        inventory: '0',
        default: index === 0
      };
      
      // 添加所有规格值
      labels.forEach(label => {
        spec[label] = combination[label];
      });
      
      return spec;
    });
    
    this.setData({ specifications });
  },

  // 生成规格组合
  generateCombinations(middle_lab, labels) {
    if (labels.length === 0) return [{}];
    
    const firstLabel = labels[0];
    const remainingLabels = labels.slice(1);
    const firstValues = middle_lab[firstLabel] || [];
    const remainingCombinations = this.generateCombinations(middle_lab, remainingLabels);
    
    const result = [];
    
    firstValues.forEach(value => {
      remainingCombinations.forEach(combination => {
        const newCombination = { ...combination };
        newCombination[firstLabel] = value;
        result.push(newCombination);
      });
    });
    
    return result;
  },

  // 设置为主营规格
  onSetdefault(e) {
    const { index } = e.currentTarget.dataset;
    const specifications = this.data.specifications;
    
    // 重置所有默认状态
    specifications.forEach(spec => {
      spec.default = false;
    });
    
    // 设置当前为默认
    specifications[index].default = true;
    
    this.setData({ specifications });
  },

  // 价格输入
  onPriceInput(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    const specifications = this.data.specifications;
    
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
  
  // 原价输入
  onprice1Input(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    const specifications = this.data.specifications;
    
    // 原价可以为0或空
    specifications[index].price1 = value;
    this.setData({ specifications });
  },
  
  // 库存输入
  onInventoryInput(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    const specifications = this.data.specifications;
    
    // 验证库存必须为非负数
    if (value && parseInt(value) < 0) {
      wx.showToast({
        title: '库存不能为负数',
        icon: 'none'
      });
      return;
    }
    
    specifications[index].inventory = value || '0';
    this.setData({ specifications });
  },

  // 添加规格图片
  onAddSpecificationImage(e) {
    const { index } = e.currentTarget.dataset;
    
    wx.chooseImage({
      count: 1,
      success: (res) => {
        const specifications = this.data.specifications;
        specifications[index].temfileUrl = res.tempFilePaths[0];
        this.setData({ specifications });
      }
    });
  },

  // 售后期限输入
  onAfterSalesDaysInput(e) {
    this.setData({
      afterSalesDays: parseInt(e.detail.value) || 0
    });
  },

  // 添加详情图片
  onAddDetailImage() {
    console.log('开始选择图片...');
    
    const detailImages = this.data.detailImages;
    const imageCount = Object.keys(detailImages).length;
    const maxTotalCount = 20;
    const remainingCount = maxTotalCount - imageCount;
    
    if (remainingCount <= 0) {
      wx.showToast({
        title: '已达到20张图片上限',
        icon: 'none',
        duration: 2000
      });
      return;
    }
    
    console.log('当前图片数量:', imageCount, '可添加数量:', remainingCount);
    
    // 使用较新的wx.chooseMedia API，对批量选择有更好的支持
    wx.chooseMedia({
      count: Math.min(remainingCount, 20), // 最多选择9张
      mediaType: ['image'], // 只选择图片
      sourceType: ['album'], // 从相册选择
      sizeType: ['compressed'],
      success: (res) => {
        console.log('选择媒体成功，返回结果:', res);
        console.log('选择的图片数量:', res.tempFiles.length);
        
        // 使用深拷贝创建新的图片对象
        const newDetailImages = JSON.parse(JSON.stringify(detailImages));
        // 获取当前最大key值
        let maxKey = 0;
        Object.keys(newDetailImages).forEach(key => {
          const numKey = parseInt(key);
          if (numKey > maxKey) {
            maxKey = numKey;
          }
        });
        
        // 添加新选择的图片
        res.tempFiles.forEach((file, index) => {
          maxKey++;
          newDetailImages[maxKey] = { url: file.tempFilePath, mediaId: -1 };
          console.log('添加图片:', maxKey, file.tempFilePath);
        });
        
        // 更新排序后的键数组
        const newSortedKeys = [...this.data.sortedDetailImageKeys];
        for (let i = 1; i <= res.tempFiles.length; i++) {
          newSortedKeys.push(maxKey - res.tempFiles.length + i);
        }
        
        console.log('添加后的图片数据:', newDetailImages);
        
        // 更新页面数据
        this.setData({
          detailImages: newDetailImages,
          sortedDetailImageKeys: newSortedKeys
        });
        
        wx.showToast({
          title: `成功添加${res.tempFiles.length}张图片`,
          icon: 'success',
          duration: 2000
        });
      },
      fail: (err) => {
        console.error('选择图片失败:', err);
        if (err.errMsg && err.errMsg.indexOf('cancel') === -1) {
          wx.showToast({
            title: '选择图片失败',
            icon: 'none',
            duration: 2000
          });
        }
      }
    });
  },

  // 删除规格图片
  onDeleteSpecificationImage(e) {
    const { index } = e.currentTarget.dataset;
    const specifications = this.data.specifications;
    specifications[index].temfileUrl = ''; // 清空图片路径
    this.setData({ specifications });
  },

  // 删除详情图片
  onDeleteDetailImage(e) {
    const { key } = e.currentTarget.dataset;
    const deleteKey = parseInt(key);
    const detailImages = {...this.data.detailImages};
    delete detailImages[key];
    
    // 创建新的detailImages对象，对删除后的key进行重新排序（删除位置后的key减1）
    const newDetailImages = {};
    const newSortedKeys = [];
    
    // 遍历所有key，将大于删除位置的key减1
    Object.keys(detailImages).forEach(k => {
      const currentKey = parseInt(k);
      if (currentKey > deleteKey) {
        // 对于大于删除位置的key，减1
        const newKey = currentKey - 1;
        newDetailImages[newKey] = detailImages[k];
        newSortedKeys.push(newKey);
      } else {
        // 对于小于等于删除位置的key，保持不变
        newDetailImages[currentKey] = detailImages[k];
        newSortedKeys.push(currentKey);
      }
    });
    
    this.setData({ 
      detailImages: newDetailImages,
      sortedDetailImageKeys: newSortedKeys.sort((a, b) => a - b) 
    });
    
    // 打印删除后的detailImages
    console.log('删除详情图片后:', this.data.detailImages);
  },

  // 添加视频
  onAddVideo() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['video'],
      sourceType: ['album', 'camera'],
      maxDuration: 60,
      camera: 'back',
      success: (res) => {
        this.setData({
          videoUrl: res.tempFiles[0].tempFilePath,
          videoChanged: true
        });
      }
    });
  },

  // 删除视频
  onDeleteVideo() {
    this.setData({
      videoUrl: '',
      videoChanged: false
    });
  },

  // 说明输入
  onDescriptionInput(e) {
    // 确保不超过最大长度限制
    let value = e.detail.value;
    if (value.length > 254) {
      value = value.substring(0, 254);
      wx.showToast({
        title: '说明长度不能超过254字符',
        icon: 'none'
      });
    }
    this.setData({
      description: value
    });
  },

  // 预览
  onPreview() {
    // 将详情图重排为0起始的sortindex键
    const orderRaw = (this.data.sortedDetailImageKeys && this.data.sortedDetailImageKeys.length > 0)
      ? [...this.data.sortedDetailImageKeys].sort((a, b) => Number(a) - Number(b))
      : Object.keys(this.data.detailImages || {}).sort((a, b) => Number(a) - Number(b));
    const order = orderRaw.map(k => String(k));

    const previewDetailImages = {};
    order.forEach((key, idx) => {
      const item = (this.data.detailImages && this.data.detailImages[key]) || {};
      const inferredMediaId = (item.mediaId !== undefined) ? item.mediaId : (/^\d+$/.test(key) ? Number(key) : -1);
      previewDetailImages[String(idx)] = {
        url: item.url || '',
        mediaId: inferredMediaId
      };
    });

    const payload = {
      productName: this.data.productName,
      productType: this.data.productType,
      detailType: this.data.detailType,
      middle_lab: this.data.middle_lab,
      labKeys: this.data.labKeys,
      specifications: this.data.specifications.map(spec => ({ ...spec, imageUrl: 'changed' })),
      afterSalesDays: this.data.afterSalesDays,
      videoUrl: this.data.videoUrl,
      videoChanged: this.data.videoChanged,
      description: this.data.description,
      detailImages: previewDetailImages,
      sortedDetailImageKeys: Object.keys(previewDetailImages)
    };

    // 跳转到商品详情页面并传递数据，附带changed=true
    wx.navigateTo({
      url: '/pages/sell/product-detail/index?data=' + JSON.stringify(payload) + '&create=true'
    });
  },
  
  // 页面加载
  onLoad(options) {
    // 保存商品ID到data中
    if (options.id) {
      this.setData({
        productId: options.id
      });
      // 这里可以添加加载商品数据的逻辑
    }
    
    // 初始化labKeys数组
    this.updateLabKeys();
    
    // 初始化排序后的键数组
    const detailImages = this.data.detailImages;
    const sortedDetailImageKeys = Object.keys(detailImages)
      .map(k => parseInt(k))
      .sort((a, b) => a - b);
    
    this.setData({ sortedDetailImageKeys });
  },
  
  // 表单提交
  onSubmit() {
    const { productId, productName, productType, middle_lab, specifications, afterSalesDays, detailImages, videoUrl, description } = this.data;
    
    // 验证商品名称
    if (!productName || productName.trim() === '') {
      wx.showToast({
        title: '请输入商品名称',
        icon: 'none'
      });
      return;
    }
    
    // 验证规格价格
    for (let i = 0; i < specifications.length; i++) {
      const spec = specifications[i];
      if (!spec.price || parseFloat(spec.price) <= 0) {
        wx.showToast({
          title: `请为规格组合 ${i + 1} 设置正确的价格`,
          icon: 'none'
        });
        return;
      }
      
      // 验证库存
      if (!spec.inventory || parseInt(spec.inventory) < 0) {
        wx.showToast({
          title: `请为规格组合 ${i + 1} 设置正确的库存`,
          icon: 'none'
        });
        return;
      }
    }
    
    // 检查是否有详情图或视频
    const hasDetailImages = detailImages && Object.keys(detailImages).length > 0;
    if (!hasDetailImages && (!videoUrl || videoUrl === '')) {
      wx.showToast({ 
        title: '请至少添加一张详情图或一个视频', 
        icon: 'none' 
      });
      return;
    }
    
    wx.showLoading({
      title: '提交中...',
    });
    
    // 创建Promise数组用于处理所有图片和视频
    const promises = [];
    
    // 构建详情图Promise，按sortindex排序并保留mediaId
    const sortedKeys = Object.keys(detailImages || {}).sort((a, b) => Number(a) - Number(b));
    const detailImagePromises = sortedKeys.map(key => {
      const item = detailImages[key] || {};
      const url = item.url || '';
      const mediaId = item.mediaId !== undefined ? item.mediaId : -1;
      const isNew = mediaId === -1;
      if (!url) {
        return Promise.resolve({ key, url: '', mediaId });
      }
      if (isNew) {
        return imageConverter.conversionAddressToBase64(url)
          .then(encoded => ({ key, url: encoded, mediaId: -1 }))
          .catch(() => ({ key, url, mediaId: -1 }));
      }
      return Promise.resolve({ key, url, mediaId });
    });
    promises.push(Promise.all(detailImagePromises));
    
    // 处理视频
    if (videoUrl) {
      promises.push(imageConverter.conversionAddressToBase64(videoUrl));
    } else {
      promises.push(Promise.resolve(''));
    }
      
      // 等待所有图片和视频处理完成
      Promise.all(promises).then(([detailImageEntries, encodedVideoUrl]) => {
        console.log('详情图片条目:', detailImageEntries);
        console.log('编码后的视频:', encodedVideoUrl);
        
        // 组装提交的详情图片map：{sortindex: {url, mediaId}}
        const submitDetailImages = {};
        (detailImageEntries || []).forEach(entry => {
          if (!entry || !entry.key) return;
          submitDetailImages[entry.key] = { url: entry.url, mediaId: entry.mediaId };
        });
        
        const submitData = {
          productName: productName.trim(),
          productType,
          detailType: this.data.detailType,
          middle_lab,
          specifications: specifications.map(spec => ({
            ...spec,
            inventory: parseInt(spec.inventory) || 0,
            imageUrl: 'changed'
          })),
          afterSalesDays: parseInt(afterSalesDays) || 0,
          detailImages: submitDetailImages,
          videoUrl: encodedVideoUrl,
          description: description.trim()
        };
        
        if (productId) {
          submitData.productId = productId;
        }
        
        console.log('提交数据:', submitData);
        
        const app = getApp();
        
        // 确定API路径，有productId时调用update接口，否则调用create接口
        const apiUrl = productId ? `${app.globalData.baseUrl}/product/update` : `${app.globalData.baseUrl}/product/create`;
        
        // 调用后端接口
        app.request({
          url: apiUrl,
          method: 'POST',
          data: submitData,
          header: {
            'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
            'content-type': 'application/json'
          },
      success: (res) => {
        // 检查响应是否存在且有效
        if (!res || !res.data) {
          wx.showToast({
            title: '服务器响应异常',
            icon: 'error'
          });
          return;
        }
        
        if (res.data.code === 200) {
          const message = productId ? '更新成功' : '提交成功';
          wx.showToast({
            title: message,
            icon: 'success'
          });
          // 根据操作类型决定跳转行为
          setTimeout(() => {
            if (productId) {
              // 更新操作，返回上一页
              wx.navigateBack();
            } else {
              // 创建操作，跳转到商品管理页面
              wx.navigateTo({
                url: '/pages/sell/product-management/index'
              });
            }
          }, 1500);
        } else {
          wx.showToast({
            title: res.data.msg || (productId ? '更新失败' : '提交失败'),
            icon: 'none'
          });
        }
      },
      fail: (err) => {
        console.error('提交失败:', err);
        wx.showToast({
          title: '网络请求失败，请检查网络连接',
          icon: 'none'
        });
      },
      complete: () => {
        wx.hideLoading();
      }
    });
      }).catch((error) => {
        console.error('图片/视频处理失败:', error);
        wx.hideLoading();
        wx.showToast({ title: '图片处理失败，请重试', icon: 'none' });
      });
  }
});