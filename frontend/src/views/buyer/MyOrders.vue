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
          <el-table-column label="操作" width="280">
            <template slot-scope="scope">
              <el-button v-if="scope.row.status === 'PENDING'" type="warning" size="mini" @click="goPay(scope.row)">去支付</el-button>
              <el-button v-if="scope.row.status === 'PENDING'" type="danger" size="mini" @click="handleCancel(scope.row)">取消</el-button>
              <el-button v-if="scope.row.status === 'PAID'" type="success" size="mini" @click="showQr(scope.row)">查看二维码</el-button>
              <el-button v-if="scope.row.status === 'PAID'" type="primary" size="mini" @click="openTransfer(scope.row)">转让</el-button>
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

        <el-dialog title="转让票" :visible.sync="transferVisible" width="400px">
          <el-form :model="transferForm" label-width="80px">
            <el-form-item label="订单号">
              <span>{{ transferForm.orderNo }}</span>
            </el-form-item>
            <el-form-item label="原价">
              <span>¥{{ transferForm.originalPrice }}</span>
            </el-form-item>
            <el-form-item label="转让价格">
              <el-input-number v-model="transferForm.askingPrice" :min="0" :precision="2" :step="10"></el-input-number>
            </el-form-item>
          </el-form>
          <span slot="footer">
            <el-button @click="transferVisible = false">取消</el-button>
            <el-button type="primary" @click="submitTransfer">确认挂牌</el-button>
          </span>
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
      currentOrderNo: '',
      transferVisible: false,
      transferForm: {
        orderId: null,
        orderNo: '',
        originalPrice: 0,
        askingPrice: 0
      }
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
    openTransfer(order) {
      this.transferForm.orderId = order.id
      this.transferForm.orderNo = order.orderNo
      this.transferForm.originalPrice = order.totalAmount
      this.transferForm.askingPrice = Number(order.totalAmount)
      this.transferVisible = true
    },
    async submitTransfer() {
      try {
        await api.createTransferListing(this.transferForm.orderId, this.transferForm.askingPrice)
        this.$message.success('挂牌成功，已上架转让市场')
        this.transferVisible = false
        this.loadOrders()
      } catch (e) {
        this.$message.error(e.response ? e.response.data : '挂牌失败')
      }
    },
    getStatusType(status) {
      const map = { PENDING: 'warning', PAID: 'success', TIMEOUT: 'danger', CANCELLED: 'info', TRANSFERRED: 'info' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { PENDING: '待支付', PAID: '已支付', TIMEOUT: '已超时', CANCELLED: '已取消', TRANSFERRED: '已转让' }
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
