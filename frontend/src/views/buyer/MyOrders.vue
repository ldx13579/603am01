<template>
  <div class="my-orders">
    <el-container>
      <el-main>
        <h2>我的订单</h2>
        <el-table :data="orders" style="width:100%" stripe>
          <el-table-column prop="orderNo" label="订单号" width="180"></el-table-column>
          <el-table-column label="金额">
            <template slot-scope="scope">¥{{ scope.row.totalAmount }}</template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="80"></el-table-column>
          <el-table-column label="状态" width="100">
            <template slot-scope="scope">
              <el-tag :type="getStatusType(scope.row.status)" size="small">{{ getStatusText(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="下单时间" width="180">
            <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="220">
            <template slot-scope="scope">
              <el-button v-if="scope.row.status === 'PENDING'" type="warning" size="mini" @click="goPay(scope.row)">去支付</el-button>
              <el-button v-if="scope.row.status === 'PENDING'" type="danger" size="mini" @click="handleCancel(scope.row)">取消</el-button>
              <el-button v-if="scope.row.status === 'PAID'" type="success" size="mini" @click="showQr(scope.row)">查看二维码</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="orders.length === 0" description="暂无订单"></el-empty>

        <el-dialog title="入场二维码" :visible.sync="qrVisible" width="350px" center>
          <div style="text-align:center">
            <img :src="currentQr" alt="QR" style="width:200px;height:200px" />
            <p>订单号: {{ currentOrderNo }}</p>
          </div>
        </el-dialog>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'MyOrders',
  data() {
    return {
      orders: [],
      qrVisible: false,
      currentQr: '',
      currentOrderNo: ''
    }
  },
  created() {
    this.loadOrders()
  },
  methods: {
    async loadOrders() {
      const res = await api.getMyOrders()
      this.orders = res.data.reverse()
    },
    async handleCancel(order) {
      try {
        await this.$confirm('确定要取消该订单吗？取消后库存将恢复。', '提示', { type: 'warning' })
        await api.cancelOrder(order.orderNo)
        this.$message.success('订单已取消')
        this.loadOrders()
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response ? e.response.data : '取消失败')
        }
      }
    },
    goPay(order) {
      this.$router.push(`/payment/${order.orderNo}`)
    },
    showQr(order) {
      this.currentQr = order.qrCode
      this.currentOrderNo = order.orderNo
      this.qrVisible = true
    },
    getStatusType(status) {
      const map = { PENDING: 'warning', PAID: 'success', TIMEOUT: 'danger', CANCELLED: 'info' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { PENDING: '待支付', PAID: '已支付', TIMEOUT: '已超时', CANCELLED: '已取消' }
      return map[status] || status
    },
    formatTime(time) {
      if (!time) return ''
      return time.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.my-orders { padding: 20px; }
</style>
