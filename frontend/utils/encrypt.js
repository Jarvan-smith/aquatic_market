// 引入本地的jsencrypt.min.js文件
const JSEncrypt = require('./jsencrypt.min.js');
const rsaEncrypt = (data, publicKey) => {
  try {
    console.log('尝试使用RSA加密数据');
    // 确保数据为字符串
    const dataStr = typeof data === 'string' ? data : String(data);
    // 尝试使用JSEncrypt库
    let encryptedData;
    // 创建JSEncrypt实例
    const rsa = new JSEncrypt();
    // 规范化公钥格式
    let formattedPublicKey = publicKey.replace(/\s+/g, '');
    if (!formattedPublicKey.startsWith('-----BEGIN PUBLIC KEY-----')) {
      formattedPublicKey = `-----BEGIN PUBLIC KEY-----${formattedPublicKey}-----END PUBLIC KEY-----`;
    }
    formattedPublicKey = formattedPublicKey.replace(/\n/g, '');
    // 设置公钥
    rsa.setPublicKey(formattedPublicKey);
    // 执行加密
    encryptedData = rsa.encryptLong ? rsa.encryptLong(dataStr) : rsa.encrypt(dataStr);
    if (encryptedData) {
      console.log('使用JSEncrypt库加密成功');
      return encryptedData;
    } else {
      console.error('RSA加密失败，返回空结果');
      // 抛出明确的错误，确保调用者能够捕获
      throw new Error('RSA encryption failed: no encrypted data returned');
    }
  } catch (jsError) {
    console.warn('JSEncrypt库加载或使用失败:', jsError.message);
    // 重新抛出错误，确保调用者能够捕获
    throw new Error('RSA encryption failed: ' + jsError.message);
  }
};
module.exports = {
  rsaEncrypt
};