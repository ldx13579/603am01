<template>
  <div class="my-transfers">
    <el-container>
      <el-main>
        <h2>我的转让</h2>

        <el-table :data="listings" style="width:100%" stripe v-loading="loading">
          <el-table-column prop="id" label="挂单号" width="80"></el-table-column>
          <el-table-column prop="orderId" label="原订单ID" width="100"></el-table-column>
          <el-table-column label="转让价格">
            <template slot-scope="scope">
              <span style="color:#f56c6c;font-weight:bold">¥{{ scope.row.askingPrice }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template slot-scope="scope">
              <el-tag :type="getStatusType(scope.row.status)" size="small">{{ getStatusText(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="买家ID" width="80">
            <template slot-scope="scope">{{ scope.row.buyerId || '-' }}</template>
          </el-table-column>
          <el-table-column label="挂牌时间" width="180">
            <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="成交时间" width="180">
            <template slot-scope="scope">{{ formatTime(scope.row.soldAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100">
            <template slot-scope="scope">
              <el-button v-if="scope.row.status === 'ACTIVE'" type="danger" size="mini" @click="handleCancel(scope.row)">取消</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-empty v-if="!loading && listings.length === 0" description="暂无转让记录"></el-empty>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'MyTransfers',
  data() {
    return {
      listings: [],
      loading: false
    }
  },
  created() {
    this.loadListings()
  },
  methods: {
    async loadListings() {
      this.loading = true
      try {
        const res = await api.getMyTransfers()
        this.listings = res.data
      } catch (e) {
        this.$message.error('加载转让记录失败')
      } finally {
        this.loading = false
      }
    },
    async handleCancel(listing) {
      try {
        await this.$confirm('确定要取消该挂单吗？', '提示', { type: 'warning' })
        await api.cancelTransferListing(listing.id)
        this.$message.success('挂单已取消')
        this.loadListings()
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response ? e.response.data : '取消失败')
        }
      }
    },
    getStatusType(status) {
      const map = { ACTIVE: 'warning', SOLD: 'success', CANCELLED: 'info' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { ACTIVE: '挂牌中', SOLD: '已售出', CANCELLED: '已取消' }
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
.my-transfers { padding: 20px; }
</style>
