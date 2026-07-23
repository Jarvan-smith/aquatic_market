// 修改地址页面逻辑
const app = getApp();
// 导入省市级数据
const provinceAndCity = require('../../../utils/provinceAndCity.js');

Page({
  data: {
    // 表单数据
    formData: {
      id: '',
      fullName: '',
      phoneNum: '',
      province: '',
      city: '',
      district: '', // 显示的省市区字符串
      addressDetail: '',
    },
    
    // 是否是收货地址（否则为发货地址）
    isReceivingAddress: true,
    
    // 地区选择器相关
    showDistrictSelector: false,
    activeDistrictTab: 'province',
    provinces: [],
    cities: [],
    // 当前选择的地区信息
    selectedProvince: '',
    selectedProvinceId: '',
    selectedCity: '',
    selectedCityId: ''
  },

  onLoad: function(options) {
    // 获取传递过来的地址对象参数
    if (options.address) {
      try {
        // 先解码URL编码的字符串，再解析JSON
        const addressData = JSON.parse(decodeURIComponent(options.address));
        // 填充表单数据
        this.setData({
          formData: {
            id: addressData.id || '',
            fullName: addressData.fullName || '',
            phoneNum: addressData.phoneNum || '',
            province: addressData.province || '',
            city: addressData.city || '',
            // 确保即使有单独的地区字符串也能正确显示
            district: addressData.district 
              ? addressData.district 
              : (addressData.province && addressData.city 
                ? `${addressData.province} ${addressData.city}` 
                : ''),
            addressDetail: addressData.addressDetail || ''
          }
        });
        
        // 设置已选择的省份和城市信息
        if (addressData.province && addressData.city) {
          this.setData({
            selectedProvince: addressData.province,
            selectedCity: addressData.city
          });
        }
      } catch (e) {
        console.error('解析地址数据失败:', e);
      }
    }
    
    // 获取是否为收货地址的标志
    if (options.isReceivingAddress !== undefined) {
      this.setData({
        isReceivingAddress: options.isReceivingAddress === 'true'
      });
    }
    
    // 初始化省份数据
    this.initProvinceData();
  },
  
  /**
   * 初始化省份数据
   */
  initProvinceData: function() {
    try {
      // 安全地访问provinceAndCity数据，只使用用户提供的数据结构
      let provinces = [];
      
      // 严格按照provinceAndCity.files[0].children结构解析省份数据
      if (provinceAndCity && Array.isArray(provinceAndCity.files) && 
          provinceAndCity.files[0] && Array.isArray(provinceAndCity.files[0].children)) {
        
        provinces = provinceAndCity.files[0].children.map(item => ({
          id: item.filename || '',
          name: item.name || ''
        }));
        
        console.log('成功获取省份数据，数量:', provinces.length);
      } else {
        console.log('provinceAndCity数据结构不符合预期');
      }
      
      // 确保有省份数据
      if (provinces.length === 0) {
        console.log('未获取到省份数据');
      }
      
      this.setData({
        provinces: provinces
      });
    } catch (error) {
      console.error('获取省份数据失败:', error);
      this.setData({
        provinces: []
      });
    }
  },
  
  /**
   * 根据省份ID获取城市数据
   */
  getCityData: function(provinceId) {
    try {
      let citiesList = [];
      
      // 严格按照provinceAndCity.files[0].children结构解析城市数据
      if (provinceAndCity && Array.isArray(provinceAndCity.files) && 
          provinceAndCity.files[0] && Array.isArray(provinceAndCity.files[0].children)) {
        
        // 查找对应省份
        const selectedProvince = provinceAndCity.files[0].children.find(
          p => p.filename === provinceId
        );
        
        // 检查是否有城市数据
        if (selectedProvince && Array.isArray(selectedProvince.children)) {
          citiesList = selectedProvince.children.map(city => ({
            id: city.filename || '',
            name: city.name || ''
          }));
          
          console.log(`成功获取${selectedProvince.name}的城市数据，数量:`, citiesList.length);
        } else {
          console.log(`未找到${provinceId}的城市数据`);
        }
      }
      
      // 对于直辖市等没有子城市的情况，将其自身作为城市选项
      if (citiesList.length === 0) {
        // 查找省份名称
        const province = provinceAndCity.files[0]?.children?.find(
          p => p.filename === provinceId
        );
        
        if (province) {
          citiesList = [{ id: provinceId, name: province.name }];
        }
      }
      
      return citiesList;
    } catch (error) {
      console.error('获取城市数据失败:', error);
      return [];
    }
  },
  
  // 打开地区选择器
  showDistrictSelector: function() {
    this.setData({
      showDistrictSelector: true,
      activeDistrictTab: 'province'
    });
  },
  
  // 隐藏地区选择器
  hideDistrictSelector: function() {
    this.setData({
      showDistrictSelector: false
    });
  },
  
  // 切换到省份Tab
  switchToProvinceTab: function() {
    this.setData({
      activeDistrictTab: 'province'
    });
  },
  
  // 切换到城市Tab
  switchToCityTab: function() {
    if (this.data.selectedProvince) {
      this.setData({
        activeDistrictTab: 'city'
      });
    }
  },
  

  
  // 选择省份
  selectProvince: function(e) {
    const { id, name } = e.currentTarget.dataset;
    const cities = this.getCityData(id);
    
    this.setData({
      selectedProvince: name,
      selectedProvinceId: id,
      cities: cities,
      activeDistrictTab: 'city',
      selectedCity: '',
      selectedCityId: ''
    });
    
    console.log('已选择省份:', name, '城市数量:', cities.length);
  },
  
  // 选择城市 - 选择城市后完成整个地区选择
  selectCity: function(e) {
    const { id, name } = e.currentTarget.dataset;
    const { selectedProvince } = this.data;
    
    // 处理城市ID可能包含路径的情况，只取最后部分
    let cleanCityId = id;
    if (id.includes('/')) {
      const parts = id.split('/');
      cleanCityId = parts[parts.length - 1];
    }
    
    // 构建完整地区字符串
    const fullDistrict = `${selectedProvince} ${name}`;
    
    this.setData({
      selectedCity: name,
      selectedCityId: cleanCityId,
      'formData.province': selectedProvince,
      'formData.city': name,
      'formData.district': fullDistrict,
      showDistrictSelector: false
    });
    
    console.log('已选择城市:', name, '清理后的城市ID:', cleanCityId);
  },
  
  // 处理输入
  handleInput: function(e) {
    const field = e.currentTarget.dataset.field;
    const value = e.detail.value;
    
    this.setData({
      [`formData.${field}`]: value
    });
  },
  
  // 关闭页面
  closePage: function() {
    wx.navigateBack();
  },
  
  // 验证手机号格式
  validatePhone: function(phone) {
    const reg = /^1[3-9]\d{9}$/;
    return reg.test(phone);
  },
  
  // 保存地址
  saveAddress: function() {
    const { isReceivingAddress, formData } = this.data;
    
    // 表单验证
    if (!formData.fullName) {
      wx.showToast({ title: '请输入姓名', icon: 'none' });
      return;
    }
    
    if (!formData.phoneNum) {
      wx.showToast({ title: '请输入手机号', icon: 'none' });
      return;
    }
    
    if (!this.validatePhone(formData.phoneNum)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' });
      return;
    }
    
    if (!formData.district) {
      wx.showToast({ title: '请选择地区', icon: 'none' });
      return;
    }
    
    if (!formData.addressDetail) {
      wx.showToast({ title: '请输入详细地址', icon: 'none' });
      return;
    }
    
    // 准备请求数据
    const requestData = {
      id: formData.id,
      isReceivingAddress: isReceivingAddress,
      district: formData.district,
      addressDetail: formData.addressDetail,
      fullName: formData.fullName,
      phoneNum: formData.phoneNum
    };
    
    // 显示加载提示
    wx.showLoading({
      title: '保存中...',
    });
    
    // 使用app.request和promise链调用修改地址接口
    app.request({
      url: `${app.globalData.baseUrl}/role/changAddress`, // 使用全局baseUrl
      method: 'POST',
      data: requestData
    })
    .then(res => {
      if (res.data && res.data.code === 200) {
        return new Promise((resolve) => {
          wx.showToast({
            title: '保存成功',
            icon: 'success',
            success: resolve
          });
        });
      } else {
        throw new Error(res.data.message || '保存失败');
      }
    })
    .then(() => {
      // 保存成功后返回上一页
      return new Promise((resolve) => {
        setTimeout(() => {
          wx.navigateBack();
          resolve();
        }, 1500);
      });
    })
    .catch(err => {
      console.error('保存地址失败:', err);
      wx.showToast({
        title: err.message || '网络错误，请重试',
        icon: 'none'
      });
    })
    .finally(() => {
      wx.hideLoading();
    });
  }
});