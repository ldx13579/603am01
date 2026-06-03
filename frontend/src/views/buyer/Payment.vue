<template>
  <div class="payment-page">
    <el-container>
      <el-main>
        <el-card class="pay-card" v-if="order">
          <div style="text-align:center">
            <h2 style="color:#409EFF">模拟微信支付</h2>
            <div class="wechat-icon">
              <i class="el-icon-wallet" style="font-size:60px;color:#07c160"></i>
            </div>
            <el-descriptions :column="1" border style="margin:20px 0">
              <el-descriptions-item label="订单号">{{ order.orderNo }}</el-descriptions-item>
              <el-descriptions-item label="支付金额">
                <span style="color:#f56c6c;font-size:24px;font-weight:bold">¥{{ order.totalAmount }}</span>
              </el-descriptions-item>
              <el-descriptions-item label="数量">{{ order.quantity }} 张</el-descriptions-item>
              <el-descriptions-item label="订单状态">
                <el-tag :type="statusType">{{ statusText }}</el-tag>
              </el-descriptions-item>
            </el-descriptions>

            <div v-if="order.status === 'PENDING'">
              <el-button type="success" size="large" @click="handlePay" style="width:200px;font-size:16px">
                <i class="el-icon-check"></i> 确认已支付
              </el-button>
              <p style="color:#999;margin-top:10px;font-size:12px">点击按钮模拟微信支付成功</p>
              <p style="color:#f56c6c;font-size:12px">订单将在2分钟后超时自动取消</p>
            </div>

            <div v-if="order.status === 'PAID' && order.qrCode">
              <el-divider>入场二维码</el-divider>
              <img :src="order.qrCode" alt="QR Code" style="width:200px;height:200px" />
              <p style="color:#999;font-size:12px">请凭此二维码入场签到</p>
            </div>
          </div>
        </el-card>
        <div style="text-align:center;margin-top:15px">
          <el-button @click="$router.push('/my-orders')">查看我的订单</el-button>
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'Payment',
  data() {
    return { order: null }
  },
  computed: {
    statusType() {
      const map = { PENDING: 'warning', PAID: 'success', TIMEOUT: 'danger', CANCELLED: 'info' }
      return map[this.order.status] || 'info'
    },
    statusText() {
      const map = { PENDING: '待支付', PAID: '已支付', TIMEOUT: '已超时', CANCELLED: '已取消' }
      return map[this.order.status] || this.order.status
    }
  },
  created() {
    this.loadOrder()
  },
  methods: {
    async loadOrder() {
      const orderNo = this.$route.params.orderNo
      const res = await api.getOrder(orderNo)
      this.order = res.data
    },
    async handlePay() {
      try {
        const res = await api.simulatePay(this.order.orderNo)
        this.order = res.data
        this.$message.success('支付成功！已生成入场二维码')
      } catch (e) {
        this.$message.error(e.response ? e.response.data : '支付失败')
        this.loadOrder()
      }
    }
  }
}
</script>

<style scoped>
.payment-page { padding: 20px; display: flex; justify-content: center; }
.pay-card { width: 500px; }
.wechat-icon { margin: 20px 0; }
</style>
