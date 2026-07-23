// 注册页面逻辑层
// 实现用户注册完整流程：
// 1. 头像选择与上传
// 2. 昵称输入处理
// 3. 手机号实时验证
// 4. RSA加密与签名生成
// 5. 表单提交与错误处理
const app = getApp();
// 使用CommonJS方式导入加密模块（微信小程序环境兼容）
const encryptUtils = require('../../../utils/encrypt');
const imageConverter = require('../../../utils/imageConverter');

Page({
    data: {
        sessionKey:app.globalData.sessionKey,
        publicKey: app.globalData.publicKey,
        nickname: '',
        avatarUrl: '',
        phoneCode: '',
        canSubmit: false
    },
  /**
   * 生命周期函数--监听页面显示
   */
  onShow() {
    // 每次页面显示时更新全局数据 
    this.setData({
      sessionKey: app.globalData.sessionKey,
      publicKey: app.globalData.publicKey
    })
  },
  /** 头像选择处理 */
  onChooseAvatar(e) {
    // const savedPath = wx.getFileSystemManager().saveFileSync(e.detail.avatarUrl,`${wx.env.USER_DATA_PATH}/avatar_${Date.now()}.jpg`)
    // 显示头像
    this.setData({avatarUrl: e.detail.avatarUrl})
    console.log('this.data.avatarUrl:',this.data.avatarUrl)
    this.checkSubmitable()
  },

  /** 昵称输入处理 */
  onNicknameInput(e) {
    this.setData({ nickname: e.detail.value });
    this.checkSubmitable();
  },

  /** 手机号授权处理 */
  onGetPhoneNumber(e) {
    if (e.detail.errMsg === 'getPhoneNumber:ok') {
      this.setData({
        phoneCode: e.detail.code,
        phoneNumber: '已获取手机号'
      });
      this.checkSubmitable();
    } else {
      console.log('e:', e)
      wx.showToast({ title: '请授权手机号', icon: 'error' });
    }
  },

  /** 检查非空 */
  checkSubmitable() {
    const { nickname, avatarUrl, phoneCode } = this.data;
    const canSubmit = !!nickname && !!avatarUrl && !!phoneCode;
    this.setData({ canSubmit });
    console.log('this.data.nickname:',this.data.nickname)
  },

  /** 表单提交处理 */
  onSubmit: async function() {
    if (!this.data.canSubmit) return;
    wx.showLoading({ title: '注册中...', mask: true });
    try {
      // 使用加密工具
      const encryptedName = encryptUtils.rsaEncrypt(this.data.nickname, this.data.publicKey);
      const encryptedcode = encryptUtils.rsaEncrypt(this.data.phoneCode, this.data.publicKey);
      await imageConverter.conversionAddressToBase64(this.data.avatarUrl, 'AVATAR', 'true');
      console.log('app.globalData.images:',app.globalData.images);
      // 提交到后端
      app.request({
        url: `${app.globalData.baseUrl}/auth/wxRegister`,
        method: 'POST',
        data: {
          images: app.globalData.images,
          nickName: encryptedName,
          phoneCode: encryptedcode,
          sessionKey: this.data.sessionKey,
        }
      }).then(uploadRes => {
        try {
          // 检查https状态码
          if (uploadRes.statusCode !== 200) {
            console.error('注册失败，状态码：', uploadRes.statusCode);
            wx.showToast({ title: uploadRes.data?.message || '注册失败', icon: 'error' });
            wx.hideLoading();
            return;
          }
          const responseData = uploadRes.data;
          this.saveTokens(responseData);
          app.globalData.isLogin = true;
          wx.hideLoading();
          wx.switchTab({url: '/pages/index/index'})
        } catch (e) {
          console.error('error:', e);
          wx.showToast({ title: '服务器响应格式错误', icon: 'error' });
          wx.hideLoading();
        }
      }).catch(uploadError => {
        console.error('注册失败:', uploadError);
        wx.showToast({ title: '注册失败', icon: 'error' });
        wx.hideLoading();
        wx.navigateTo({url: '../../../pages/index/index'})
      });
    } catch (e) {
      console.log('failed:',e)
      wx.showToast({ title: '数据处理失败', icon: 'error' });
      wx.hideLoading();
    }
  },
  // 保存用户数据
  saveTokens(responseData) {
    // 用户数据存储格式
    console.log('responseData:',responseData);
    const role = responseData.role;
    console.log('role:',role);
    const Data = {
      accessToken: responseData.accessToken,
      refreshToken: responseData.refreshToken,
      roleType: responseData.roleType,
      avatarUrl: responseData.avatarUrl,
      phoneNum: responseData.phoneNum,
      nickName: responseData.nickName,
      status: responseData.status
    };
    // 使用普通对象替代Map进行存储
    const user = {};
    user[role] = Data;
    console.log('user before setstorage:',user)
    // 存储
    wx.setStorageSync('lastLoginRole', role)
    wx.setStorageSync('mediaToken', responseData.puToken)
    wx.setStorageSync('user', user);
  },

});