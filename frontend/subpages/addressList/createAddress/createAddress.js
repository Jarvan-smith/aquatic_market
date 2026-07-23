// 导入省市级数据
const provinceAndCity = require('../../../utils/provinceAndCity.js');

// 添加地址页面逻辑
Page({
  /**
   * 页面的初始数据
   */
  data: {
    // 是否为收货地址（true: 收货地址, false: 发货地址）
    isReceivingAddress: true,
    // 表单数据
    formData: {
      fullName: '',
      phoneNum: '',
      district: '',
      addressDetail: ''
    },
    // 地区选择器状态
    showDistrictSelector: false,
    // 当前激活的地区标签
    activeDistrictTab: 'province',
    // 省份数据
    provinces: [],
    // 城市数据
    cities: [],
    // 当前选择的地区信息
    selectedProvince: '',
    selectedProvinceId: '',
    selectedCity: '',
    selectedCityId: ''
  },

  /**
   * 生命周期函数--监听页面加载
   */
  onLoad: function (options) {
    console.log('provinceAndCity:',provinceAndCity);
    // 从页面参数获取isReceivingAddress值
    if (options && options.isReceivingAddress !== undefined) {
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
      // 安全地访问provinceAndCity数据，添加错误处理
      let provinces = [];
      // 检查对象结构是否正确
      if (provinceAndCity && provinceAndCity.files && Array.isArray(provinceAndCity.files) && provinceAndCity.files.length > 0) {
        const rootData = provinceAndCity.files[0];
        if (rootData.children && Array.isArray(rootData.children)) {
          provinces = rootData.children.map(item => ({
            id: item.filename,
            name: item.name
          }));
        }
      }
      
      this.setData({
        provinces: provinces
      });
    } catch (error) {
      console.error('初始化省份数据失败:', error);
      // 设置空数组作为兜底
      this.setData({
        provinces: []
      });
    }
  },

  /**
   * 获取城市数据
   */
  getCityData: function(provinceId) {
    try {
      // 安全地从provinceAndCity.js中获取对应省份的城市数据
      if (!provinceAndCity || !provinceAndCity.files || !Array.isArray(provinceAndCity.files)) {
        return [];
      }
      
      const rootData = provinceAndCity.files[0];
      if (!rootData || !rootData.children || !Array.isArray(rootData.children)) {
        return [];
      }
      
      const province = rootData.children.find(item => item.filename === provinceId);
      if (province && province.children && Array.isArray(province.children)) {
        return province.children.map(city => ({
          id: city.filename.split('/')[1] || city.filename, // 提取城市ID（从路径中或直接使用filename）
          name: city.name
        }));
      }
    } catch (error) {
      console.error('获取城市数据失败:', error);
    }
    // 返回空数组作为兜底
    return [];
  },
  /**
   * 打开地区选择器
   */
  openDistrictSelector: function() {
    this.setData({
      showDistrictSelector: true,
      activeDistrictTab: 'province'
    });
  },

  /**
   * 关闭地区选择器
   */
  closeDistrictSelector: function() {
    this.setData({
      showDistrictSelector: false
    });
  },

  /**
   * 切换地区标签
   */
  switchDistrictTab: function(e) {
    const tab = e.currentTarget.dataset.tab;
    this.setData({
      activeDistrictTab: tab
    });
  },

  /**
   * 选择省份
   */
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
  },

  /**
   * 选择城市 - 简化为选择完城市后直接完成地区选择
   */
  selectCity: function(e) {
    const { id, name } = e.currentTarget.dataset;
    const { selectedProvince } = this.data;
    const fullDistrict = `${selectedProvince} ${name}`;
    
    this.setData({
      selectedCity: name,
      selectedCityId: id,
      'formData.district': fullDistrict,
      showDistrictSelector: false
    });
  },



  /**
   * 表单输入处理函数
   */
  handleInput: function(e) {
    const { field } = e.currentTarget.dataset;
    const { value } = e.detail;
    
    // 更新对应的表单字段值
    this.setData({
      [`formData.${field}`]: value
    });
  },

  /**
   * 保存地址
   */
  saveAddress: function() {
    const { isReceivingAddress, formData } = this.data;
    
    // 表单验证
    if (!formData.fullName) {
      wx.showToast({
        title: '请输入姓名',
        icon: 'none'
      });
      return;
    }
    
    if (!formData.phoneNum) {
      wx.showToast({
        title: '请输入手机号',
        icon: 'none'
      });
      return;
    }
    
    // 简单的手机号格式验证
    const phoneRegex = /^1[3-9]\d{9}$/;
    if (!phoneRegex.test(formData.phoneNum)) {
      wx.showToast({
        title: '请输入正确的手机号',
        icon: 'none'
      });
      return;
    }
    
    if (!formData.district) {
      wx.showToast({
        title: '请选择地区',
        icon: 'none'
      });
      return;
    }
    
    if (!formData.addressDetail) {
      wx.showToast({
        title: '请输入详细地址',
        icon: 'none'
      });
      return;
    }
    
    // 准备请求数据
    const requestData = {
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
    
    // 调用添加地址接口
    // 获取app实例
    const app = getApp();
    
    // 使用app.request和promise链
    app.request({
      url: `${app.globalData.baseUrl}/role/createAddress`, // 使用全局baseUrl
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
  },

  /**
   * 关闭页面
   */
  closePage: function() {
    wx.navigateBack();
  }
});