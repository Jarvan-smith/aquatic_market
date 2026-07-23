const role = '9tsAlUjIk7oq54KclHmilA==';
const Data = {
  accessToken: 'eyJhbGciOiJIUzM4NCJ9.eyJyb2xlSWQiOiIrUmtVbVQ1QkRzTXJXMmphaUhkQ2pnPT0iLCJ0eXBlIjoiYWNjZXNzIiwic3ViIjoiQ1VTVE9NRVIiLCJpYXQiOjE3NTY4NjkzODIsImV4cCI6MTc1Njg3Mjk4Mn0.xuyenaQtISzNjKCMzqUPf5NFU5XoHqebq_A5_sC_KfSGyVaPj6VDt1DmAAMi4yp7',
  refreshToken: 'eyJhbGciOiJIUzM4NCJ9.eyJyb2xlSWQiOiIrUmtVbVQ1QkRzTXJXMmphaUhkQ2pnPT0iLCJ0eXBlIjoicmVmcmVzaCIsInN1YiI6IkNVU1RPTUVSIiwiaWF0IjoxNzU2ODY5MzgyLCJleHAiOjE3NTk0NjEzODJ9.IS8M8dwtgvrOvgbRU8s27HF3yFRBgNTWK-Bo-wHi3x7llpa7-Fqff5v_PEBd7Tr4',
  roleType: '顾客',
  avatarUrl: 'https://192.168.0.108:8096/uploads/images/2af65bf1-c63d-48cf-a65f-456f8992db00.jpg',
  phoneNum: '181*****252',
  nickName: 'jarvan'
};
// 使用普通对象替代Map进行存储
const user = {};
user[role] = Data;
console.log('user before setstorage:',user)
// 存储
wx.setStorageSync('lastLoginRole', role)
wx.setStorageSync('user', user);