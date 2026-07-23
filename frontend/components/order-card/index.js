Component({
  /**
   * 组件的属性列表
   */
  properties: {
    // 订单数据
    order: {
      type: Object,
      value: {}
    }
  },

  /**
   * 组件的初始数据
   */
  data: {
  },

  /**
   * 组件的方法列表
   */
  methods: {
    // 订单点击事件
    onOrderClick(e) {
      const orderId = this.data.order.orderId;
      this.triggerEvent('orderclick', { orderId });
    },

    // 确认收货
    onConfirmReceipt(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('confirmreceipt', { orderId });
    },

    // 查看物流
    onViewLogistics(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('viewlogistics', { orderId });
    },

    // 申请退款
    onApplyRefund(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('applyrefund', { orderId });
    },

    // 再次拼单
    onAgainGroup(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('againgroup', { orderId });
    },

    // 评价返现
    onReviewReward(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('reviewreward', { orderId });
    },

    // 查看更多
    onMoreActions(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('moreactions', { orderId });
    },

    // 支付订单
    onPayOrder(e) {
      e.stopPropagation();
      const orderId = this.data.order.orderId;
      this.triggerEvent('payorder', { orderId });
    }
  }
});
