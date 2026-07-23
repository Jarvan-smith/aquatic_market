// 通用单图预览工具（CommonJS）
// 功能：优先命中缓存的临时路径；预览前用 wx.getImageInfo 快速校验；仅预览一张

function resolvePreviewSrc(rawUrl) {
  try {
    const app = getApp && getApp();
    const cache = app && app.globalData && app.globalData.tempMedia ? app.globalData.tempMedia : {};
    const cached = rawUrl ? cache[rawUrl] : '';
    if (cached && /^wxfile:\/\//.test(cached)) return cached;
    return rawUrl || '';
  } catch (_) {
    return rawUrl || '';
  }
}

function previewImageSingle(rawUrl, options) {
  const opts = options || {};
  const showmenu = typeof opts.showmenu === 'boolean' ? opts.showmenu : true;
  const src = resolvePreviewSrc(rawUrl);

  if (!src) {
    wx.showToast({ title: '图片不可用', icon: 'none' });
    return Promise.resolve(false);
  }

  return new Promise((resolve) => {
    wx.getImageInfo({
      src,
      success: () => {
        wx.previewImage({ current: src, urls: [src], showmenu });
        resolve(true);
      },
      fail: () => {
        wx.showToast({ title: '图片不可用', icon: 'none' });
        resolve(false);
      }
    });
  });
}

exports.previewImageSingle = previewImageSingle;
exports.default = { previewImageSingle };