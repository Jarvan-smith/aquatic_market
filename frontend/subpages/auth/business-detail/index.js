// 商家详情页面逻辑
const app = getApp();
const mediaRequest = require('../../../utils/mediaRequest.js');
const imageConverter = require('../../../utils/imageConverter');

Page({
  data: {
    merchantId: '',
    merchantDetails: {},
    isLoading: true,
    isSubmitting: false,
    roleStatusText: '',
    // 图片路径
    avatarPath: '/assets/icons/default-avatar.png',
    changeLicense: false,
    changeIdFront: false,
    changeIdBack: false,
    businessLicensePath: '',
    idFrontPath: '',
    idBackPath: '',
    // 资质文件相关数据
    qualifications: [],
    currentRoleType: ''
  },

  onLoad: function(options) {
    console.log('options.id:',options.id);
    console.log('TYPEOF options.id:',typeof(options.id));
    this.setData({
      merchantId: options.id,
      currentRoleType: app.globalData.roleData?.roleType || ''
    });
    // 加载商家详情数据
    this.fetchMerchantDetails();
  },

  // 获取商家详情数据
  fetchMerchantDetails: function() {
    app.request({
      url: `${app.globalData.baseUrl}/role/merchantDetails`,
      method: 'POST',
      header: {
        'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
        'content-type': 'application/json'
      },
      data: { id: this.data.merchantId }
    }).then(res => {
      console.log('res.data:',res.data)
      if (res.data && res.data.merchantDetails) {
        const merchantDetails = res.data.merchantDetails;
        // 设置状态文本
        const roleStatusText = merchantDetails.roleStatus ;
        // 处理资质文件数据
        const qualifications = res.data.qualifications || [];
        
        this.setData({
          merchantDetails: merchantDetails,
          roleStatusText: roleStatusText,
          qualifications: qualifications
        });
        
        // 先加载头像（不需要prToken）
        this.loadAvatar(merchantDetails.avatarUrl);
        
        // 获取prToken用于加载其他图片
        this.fetchPrToken();
      } else {
        wx.showToast({ title: '获取商家详情失败', icon: 'error' });
        this.setData({ isLoading: false });
      }
    }).catch(err => {
      console.log('err:',err)
      wx.showToast({ title: '网络请求失败', icon: 'error' });
      this.setData({ isLoading: false });
    });
  },

  // 获取prToken
  fetchPrToken: function() {
    app.request({
      url: `${app.globalData.baseUrl}/api/media/permit`,
      method: 'POST',
      header: {
        'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
        'content-type': 'application/json'
      },
      data: {}
    }).then(res => {
      if (res.data && res.data.prToken) {
        app.globalData.mediaToken = res.data.prToken;
        // 加载其他图片
        this.loadOtherImages();
        this.setData({ isLoading: false });
      }
    }).catch(err => {
      console.error('获取prToken失败:', err);
      this.setData({ isLoading: false });
    });
  },

  // 加载头像
  loadAvatar: function(avatarUrl) {
    const processedUrl = this.processImageUrl(avatarUrl);
    if (!processedUrl) {
      return;
    }
    
    mediaRequest.requestMediaResource(processedUrl)
      .then(tempFilePath => {
        this.setData({ avatarPath: tempFilePath });
      })
      .catch(error => {
        console.log('加载头像失败:', error);
        // 使用默认头像
      });
  },

  // 处理图片URL，去除可能的空格
  processImageUrl: function(url) {
    if (!url) return null;
    // 去除URL两端的空格和引号
    return url.toString().trim().replace(/^["']|["']$/g, '');
  },
  
  // 加载其他需要prToken的图片
  loadOtherImages: function() {
    const { merchantDetails, qualifications } = this.data;
    
    // 使用更合适的占位图
    const avatarPlaceholder = '/assets/icons/default-avatar.png';
    const licensePlaceholder = '/assets/icons/license-example.jpg';
    
    // 加载营业执照
    const businessLicenseUrl = this.processImageUrl(merchantDetails.businessLicenseUrl);
    if (businessLicenseUrl) {
      this.setData({ businessLicensePath: licensePlaceholder }); // 先显示执照占位图
      mediaRequest.requestMediaResource(businessLicenseUrl)
        .then(tempFilePath => {
          this.setData({ businessLicensePath: tempFilePath });
        })
        .catch(error => {
          console.log('加载营业执照失败:', error);
          // 加载失败时仍使用执照占位图
        });
    } else {
      this.setData({ businessLicensePath: licensePlaceholder }); // 无URL时也显示占位图
    }
    
    // 加载身份证正面
    const idFrontUrl = this.processImageUrl(merchantDetails.idFrontUrl);
    if (idFrontUrl) {
      this.setData({ idFrontPath: licensePlaceholder }); // 先显示身份证占位图
      mediaRequest.requestMediaResource(idFrontUrl)
        .then(tempFilePath => {
          this.setData({ idFrontPath: tempFilePath });
        })
        .catch(error => {
          console.log('加载身份证正面失败:', error);
          // 加载失败时仍使用身份证占位图
        });
    } else {
      this.setData({ idFrontPath: licensePlaceholder }); // 无URL时也显示占位图
    }
    
    // 加载身份证背面
    const idBackUrl = this.processImageUrl(merchantDetails.idBackUrl);
    if (idBackUrl) {
      this.setData({ idBackPath: licensePlaceholder }); // 先显示身份证占位图
      mediaRequest.requestMediaResource(idBackUrl)
        .then(tempFilePath => {
          this.setData({ idBackPath: tempFilePath });
        })
        .catch(error => {
          console.log('加载身份证背面失败:', error);
          // 加载失败时仍使用身份证占位图
        });
    } else {
      this.setData({ idBackPath: licensePlaceholder }); // 无URL时也显示占位图
    }
    
    // 加载资质文件图片
    this.loadQualificationImages(qualifications);
    
    // 立即隐藏加载状态，不再等待图片加载完成
    this.setData({ isLoading: false });
  },
  
  // 加载资质文件图片
  loadQualificationImages: function(qualifications) {
    const updatedQualifications = [...qualifications];
    
    if (updatedQualifications.length === 0) return;
    
    updatedQualifications.forEach((item, index) => {
      if (item.qualificationUrl && !item.tempFilePath) {
        const qualificationUrl = this.processImageUrl(item.qualificationUrl);
        if (qualificationUrl) {
          // 使用现有的requestMediaResource方法
          mediaRequest.requestMediaResource(qualificationUrl)
            .then(tempFilePath => {
              // 使用setData的数组路径语法更新单个元素，避免不必要的数组复制
              this.setData({
                [`qualifications[${index}].tempFilePath`]: tempFilePath
              });
            })
            .catch(error => {
              console.log(`加载资质图片失败 [${index}]:`, error);
              // 加载失败时使用默认图片
              this.setData({
                [`qualifications[${index}].tempFilePath`]: '/assets/icons/license-example.jpg'
              });
            });
        } else {
          // URL无效时使用默认图片
          this.setData({
            [`qualifications[${index}].tempFilePath`]: '/assets/icons/license-example.jpg'
          });
        }
      }
    });
  },
  
  // 删除资质文件
  onDeleteQualification: function(e) {
    const index = e.currentTarget.dataset.index;
    
    wx.showModal({
      title: '确认删除',
      content: '确定要删除该资质文件吗？',
      success: (res) => {
        if (res.confirm) {
          const qualifications = [...this.data.qualifications];
          qualifications.splice(index, 1);
          this.setData({
            qualifications: qualifications
          });
          wx.showToast({ title: '删除成功', icon: 'success' });
        }
      }
    });
  },
  
  // 修改资质文件标题
  onTitleInput: function(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    
    // 使用setData的数组路径语法更新，避免不必要的数组复制
    this.setData({
      [`qualifications[${index}].title`]: value
    });
  },
  
  // 修改资质文件到期日
  onExpirationChange: function(e) {
    const { index } = e.currentTarget.dataset;
    const value = e.detail.value;
    
    // 使用setData的数组路径语法更新，避免不必要的数组复制
    this.setData({
      [`qualifications[${index}].expirationTime`]: value
    });
  },
  
  // 添加资质文件
  onAddQualification: function() {
    // 检查资质文件数量限制
    if (this.data.qualifications.length >= 5) {
      wx.showToast({ 
        title: '资质文件数量不能超过5个', 
        icon: 'none' 
      });
      return;
    }
    
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempFilePath = res.tempFilePaths[0];
        const newQualification = {
          id: `temp_${Date.now()}`, // 临时ID
          title: '', // 空标题，用户需要填写
          qualificationUrl: '', // 待上传
          tempFilePath: tempFilePath, // 临时文件路径
          expirationTime: ''
        };
        
        const qualifications = [...this.data.qualifications];
        qualifications.push(newQualification);
        
        this.setData({
          qualifications: qualifications
        });
        
        wx.showToast({ 
          title: '添加成功', 
          icon: 'success'
        });
      },
      fail: (error) => {
        console.log('选择图片失败:', error);
        wx.showToast({
          title: '选择图片失败',
          icon: 'none'
        });
      }
    });
  },
  
  // 预览资质图片
  previewQualificationImage: function(e) {
    const { index } = e.currentTarget.dataset;
    const qualification = this.data.qualifications[index];
    
    if (qualification.tempFilePath) {
      wx.previewImage({
        urls: [qualification.tempFilePath],
        current: qualification.tempFilePath
      });
    }
  },

  // 预览图片
  previewImage: function(e) {
    const type = e.currentTarget.dataset.type;
    let imagePath = '';
    
    // 根据类型获取对应的本地临时文件路径
    switch(type) {
      case 'license':
        imagePath = this.data.businessLicensePath;
        break;
      case 'idFront':
        imagePath = this.data.idFrontPath;
        break;
      case 'idBack':
        imagePath = this.data.idBackPath;
        break;
      default:
        return;
    }
    
    // 确保有可用的图片路径
    if (imagePath) {
      wx.previewImage({
        urls: [imagePath],
        current: imagePath,
        success: () => {
          console.log('图片预览成功');
        },
        fail: (error) => {
          console.log('图片预览失败:', error);
          wx.showToast({
            title: '预览失败',
            icon: 'error'
          });
        }
      });
    } else {
      wx.showToast({
        title: '图片未加载',
        icon: 'none'
      });
    }
  },

  // 经营地址输入
  onBusinessAddressInput: function(e) {
    const { merchantDetails } = this.data;
    merchantDetails.businessAddress = e.detail.value;
    this.setData({ merchantDetails: merchantDetails });
  },

  // 经营范围输入
  onBusinessScopeInput: function(e) {
    const { merchantDetails } = this.data;
    merchantDetails.businessScope = e.detail.value;
    this.setData({ merchantDetails: merchantDetails });
  },

  // 日期选择处理函数
  onDateChange: function(e) {
    const field = e.currentTarget.dataset.field;
    const dateString = e.detail.value;
    
    const { merchantDetails } = this.data;
    merchantDetails[field] = dateString;
    this.setData({ merchantDetails: merchantDetails });
  },
  
  // 注册日期输入 (已由日期选择器统一处理)

  // 经营类型输入
  onBusinessTypeInput: function(e) {
    const { merchantDetails } = this.data;
    merchantDetails.businessType = e.detail.value;
    this.setData({ merchantDetails: merchantDetails });
  },

  // 国家/地区代码输入
  onCountryCodeInput: function(e) {
    const { merchantDetails } = this.data;
    merchantDetails.countryCode = e.detail.value;
    this.setData({ merchantDetails: merchantDetails });
  },

  // 联系人输入
  onOperatorInput: function(e) {
    const { merchantDetails } = this.data;
    merchantDetails.operator = e.detail.value;
    this.setData({ merchantDetails: merchantDetails });
  },

  // 社会信用代码输入
  onSocialCreditCodeInput: function(e) {
    const { merchantDetails } = this.data;
    merchantDetails.socialCreditCode = e.detail.value;
    this.setData({ merchantDetails: merchantDetails });
  },

  // 保存修改的通用方法
  saveDetails: function(roleStatus) {
    // 表单验证：检查所有必填字段是否为空
    const { merchantId, merchantDetails, qualifications } = this.data;
    const { businessAddress, businessScope, businessTerm, businessType, 
           countryCode, operator, registrationDate, socialCreditCode } = merchantDetails;
    
    // 检查资质文件数量限制
    if (qualifications.length >= 6) {
      wx.showToast({ 
        title: '资质文件数量不能超过5个', 
        icon: 'none' 
      });
      return;
    }
    
    // 验证所有字段
    if (
        !businessAddress || businessAddress.trim() === '' ||
        !businessScope || businessScope.trim() === '' ||
        !businessTerm || businessTerm.trim() === '' ||
        !businessType || businessType.trim() === '' ||
        !countryCode || countryCode.trim() === '' ||
        !operator || operator.trim() === '' ||
        !registrationDate || registrationDate.trim() === '' ||
        !socialCreditCode || socialCreditCode.trim() === '') {
      wx.showToast({ title: '请填写所有字段', icon: 'none' });
      return;
    }
    
    // 验证所有资质文件的标题和到期日
    for (const qual of qualifications) {
      if (!qual.title || qual.title.trim() === '') {
        wx.showToast({
          title: '请为所有资质文件填写标题',
          icon: 'none'
        });
        return;
      }
      if (!qual.expirationTime || qual.expirationTime.trim() === '') {
        wx.showToast({
          title: '请为所有资质文件设置到期日',
          icon: 'none'
        });
        return;
      }
    }
    
    this.setData({ isSubmitting: true });
    
    // 准备提交的数据（包含可编辑字段和状态）
    // 根据审核结果设置状态文本：0-营业中，2-未正常营业
    const statusText = roleStatus === 0 ? '营业中' : '审核中';
    
    // 处理资质文件数据，保留需要提交的字段，包括临时文件路径用于标识新增的图片
    const processedQualifications = qualifications.map(item => ({
      id: item.id && !String(item.id).startsWith('temp_') ? String(item.id) : undefined,
      title: item.title || '',
      qualificationUrl: item.qualificationUrl || '',
      expirationTime: item.expirationTime || '',
      tempFilePath: item.tempFilePath || '' // 临时文件路径，用于服务端处理新增图片
    }));
    
    console.log('提交的资质文件数据:', processedQualifications);
    
    console.log('processedQualifications:', processedQualifications)
    console.log('typeof processedQualifications:', typeof(processedQualifications))
    console.log('businessLicensePath:', this.data.businessLicensePath)
    console.log('idFrontPath:', this.data.idFrontPath)
    console.log('idBackPath:', this.data.idBackPath)
    console.log('changeLicense:', this.data.changeLicense)
    console.log('changeIdFront:', this.data.changeIdFront)
    console.log('changeIdBack:', this.data.changeIdBack)
    const that = this;
    app.globalData.images = {};
    let counter = 1; // 使用递增计数器确保唯一性
    const promises = processedQualifications.map(function(element) {
      // 当element['id']为undefined时，打印element['tempFilePath']
      if (element['id'] === undefined) {
        console.log('add url:',element['tempFilePath']);
        let countstr = counter++;
        element['qualificationUrl'] = countstr.toString();
        console.log('type of qualificationUrl',typeof(element['qualificationUrl']))
        return imageConverter.conversionAddressToBase64(element['tempFilePath'], 'ROLEQUALIFICATION', 'false');
      }
      return Promise.resolve(); // 确保每个map元素都返回Promise
    })
    return Promise.all(promises).then(() => {
      // 创建证件图片转换的promises数组
      const docPromises = [];
      
      // 处理营业执照
      if (that.data.changeLicense) {
        console.log('Processing business license...');
        docPromises.push(imageConverter.conversionAddressToBase64(that.data.businessLicensePath, 'BUSINESSLICENSE', 'false'));
      }
      
      // 处理身份证正面
      if (that.data.changeIdFront) {
        console.log('Processing ID front...');
        docPromises.push(imageConverter.conversionAddressToBase64(that.data.idFrontPath, 'IDFRONT', 'false'));
      }
      
      // 处理身份证背面
      if (that.data.changeIdBack) {
        console.log('Processing ID back...');
        docPromises.push(imageConverter.conversionAddressToBase64(that.data.idBackPath, 'IDBACK', 'false'));
      }
      
      // 等待所有证件图片转换完成后再发送请求
      return Promise.all(docPromises);
    }).then(() => {
      const updateData = {
        id: this.data.merchantId,
        roleStatus: statusText,
        businessAddress: this.data.merchantDetails.businessAddress,
        businessScope: this.data.merchantDetails.businessScope,
        businessTerm: this.data.merchantDetails.businessTerm,
        businessType: this.data.merchantDetails.businessType,
        countryCode: this.data.merchantDetails.countryCode,
        operator: this.data.merchantDetails.operator,
        registrationDate: this.data.merchantDetails.registrationDate,
        socialCreditCode: this.data.merchantDetails.socialCreditCode,
        qualifications: processedQualifications,
        images: app.globalData.images
      };
      console.log('updateData:', updateData);
      console.log('type of id:', typeof(updateData.qualifications[0].id));
      // 调用保存API
      app.request({
        url: `${app.globalData.baseUrl}/role/updateDetails`,
        method: 'POST',
        header: {
          'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
          'content-type': 'application/json'
        },
        data: updateData
      })
      .then(res => {
        if (res.statusCode === 200) {
          const successMessage = roleStatus === 0 ? '通过成功' : roleStatus === 2 ? '拒绝成功' : '提交审核成功';
          wx.showToast({ 
            title: successMessage, 
            icon: 'success',
            duration: 2000,
            success: () => {
              setTimeout(() => {
                // 获取当前页面栈
                const pages = getCurrentPages();
                // 判断是否有上一页
                if (pages.length > 1) {
                  // 获取上一页实例
                  const prevPage = pages[pages.length - 2];
                  // 设置需要刷新的标志，上一页可以在onShow中检测这个标志并刷新数据
                  prevPage.setData({ needRefresh: true });
                }
                // 返回上一页
                wx.navigateBack();
              }, 2000);
            }
          });
        } else {
          const errorMessage = roleStatus === 0 ? '通过失败' : roleStatus === 2 ? '拒绝失败' : '提交审核失败';
          wx.showToast({ title: errorMessage, icon: 'error' });
        }
      })
      .catch(err => {
        const errorMessage = roleStatus === 0 ? '通过失败' : roleStatus === 2 ? '拒绝失败' : '提交审核失败';
        wx.showToast({ title: errorMessage, icon: 'error' });
        console.error('请求失败:', err);
      })
      .finally(() => {
        this.setData({ isSubmitting: false });
      });
    });
  },
  // 通过审核
  onApprove: function() {
    // 二次确认
    wx.showModal({
      title: '确认通过',
      content: '确定要通过该商家的审核吗？',
      success: (res) => {
        if (res.confirm) {
          this.saveDetails(0); // 0-通过
        }
      }
    });
  },
  
  // 拒绝审核
  onReject: function() {
    // 二次确认
    wx.showModal({
      title: '确认拒绝',
      content: '确定要拒绝该商家的审核吗？',
      success: (res) => {
        if (res.confirm) {
          this.saveDetails(2); // 2-拒绝
        }
      }
    });
  },
  
  // 页面卸载时执行
  onUnload: function() {
    const updateRoleStatus = require('../../../utils/updateRoleStatus.js');
    updateRoleStatus(app.globalData.lastLoginRole);
  },

  // 提交按钮点击处理 - 非运维角色
  onSubmit: function() {
    const app = getApp();
    // 检查角色状态，如果是营业中，显示提示信息
    if (app.globalData.roleData && app.globalData.roleData.status === '营业中') {
      wx.showToast({
        title: '若要修改资料请先歇业',
        icon: 'none',
        duration: 2000
      });
      return;
    }
    // 非运维角色提交时，使用当前状态作为默认值
    // 如果没有明确的状态，可以使用2（未正常营业）作为默认值
    this.saveDetails(1);
  },
  
  // 更改营业执照
  onChangeBusinessLicense: function() {
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempFilePath = res.tempFilePaths[0];
        this.setData({
          businessLicensePath: tempFilePath,
          changeLicense: true
        });
        wx.showToast({
          title: '营业执照已更新',
          icon: 'success'
        });
      },
      fail: (error) => {
        console.log('选择营业执照失败:', error);
        wx.showToast({
          title: '选择失败',
          icon: 'none'
        });
      }
    });
  },
  
  // 更改身份证正面
  onChangeIdFront: function() {
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempFilePath = res.tempFilePaths[0];
        this.setData({
          idFrontPath: tempFilePath,
          changeIdFront: true
        });
        wx.showToast({
          title: '身份证正面已更新',
          icon: 'success'
        });
      },
      fail: (error) => {
        console.log('选择身份证正面失败:', error);
        wx.showToast({
          title: '选择失败',
          icon: 'none'
        });
      }
    });
  },
  
  // 更改身份证背面
  onChangeIdBack: function() {
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempFilePath = res.tempFilePaths[0];
        this.setData({
          idBackPath: tempFilePath,
          changeIdBack: true
        });
        wx.showToast({
          title: '身份证背面已更新',
          icon: 'success'
        });
      },
      fail: (error) => {
        console.log('选择身份证背面失败:', error);
        wx.showToast({
          title: '选择失败',
          icon: 'none'
        });
      }
    });
  },
  
  // 歇业功能
  onCloseBusiness: function() {
    const app = getApp();
    
    // 显示确认提示框
    wx.showModal({
      title: '确认歇业',
      content: '确定歇业？',
      success: (res) => {
        if (res.confirm) {
          // 设置提交状态为加载中
          this.setData({ isSubmitting: true });
          
          // 发送POST请求到merchantColsed接口
          app.request({
            url: `${app.globalData.baseUrl}/role/merchantColsed`,
            method: 'POST',
            header: {
              'Authorization': 'Bearer ' + app.globalData.roleData.accessToken,
              'content-type': 'application/json'
            },
            data: {}
          }).then(res => {
            if (res.statusCode === 200 && res.data) {
              // 显示服务端返回的status值
              const statusValue = res.data.status !== undefined ? res.data.status : '未知';
              wx.showToast({
                title: `状态：${statusValue}`,
                icon: 'success',
                duration: 1500
              });
              
              // 调用updateRoleStatus
              const updateRoleStatus = require('../../../utils/updateRoleStatus.js');
              updateRoleStatus(app.globalData.lastLoginRole);
              
              // 延迟返回上一页，确保用户看到成功提示
              setTimeout(() => {
                wx.navigateBack();
              }, 1500);
            } else {
              wx.showToast({
                title: '歇业失败',
                icon: 'error'
              });
            }
          }).catch(err => {
            console.log('歇业请求失败:', err);
            wx.showToast({
              title: '网络请求失败',
              icon: 'error'
            });
          }).finally(() => {
            // 恢复提交状态
            this.setData({ isSubmitting: false });
          });
        }
      }
    });
  },
});