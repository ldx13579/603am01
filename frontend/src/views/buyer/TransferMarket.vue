<template>
  <div class="transfer-market">
    <el-container>
      <el-main>
        <h2>转让市场</h2>
        <el-alert type="info" :closable="false" style="margin-bottom:15px">
          以下为其他用户挂牌转让的票，购买后将获得新的二维码入场凭证。
        </el-alert>

        <el-table :data="listings" style="width:100%" stripe v-loading="loading">
          <el-table-column prop="id" label="挂单号" width="80"></el-table-column>
          <el-table-column prop="orderId" label="原订单ID" width="100"></el-table-column>
          <el-table-column label="转让价格">
            <template slot-scope="scope">
              <span style="color:#f56c6c;font-weight:bold">¥{{ scope.row.askingPrice }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="sellerId" label="卖家ID" width="80"></el-table-column>
          <el-table-column label="挂牌时间" width="180">
            <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template slot-scope="scope">
              <el-button type="primary" size="small" @click="handleBuy(scope.row)">购买</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-empty v-if="!loading && listings.length === 0" description="暂无转让票"></el-empty>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'TransferMarket',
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
        const res = await api.getTransferMarket()
        this.listings = res.data
      } catch (e) {
        this.$message.error('加载转让市场失败')
      } finally {
        this.loading = false
      }
    },
    async handleBuy(listing) {
      try {
        await this.$confirm(
          `确认以 ¥${listing.askingPrice} 购买此转让票吗？购买后将获得新的入场二维码。`,
          '确认购买',
          { type: 'info' }
        )
        const res = await api.buyTransferListing(listing.id)
        this.$message.success('购买成功！新票已生成')
        this.$router.push(`/my-orders`)
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response ? e.response.data : '购买失败')
        }
      }
    },
    formatTime(time) {
      if (!time) return ''
      return time.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.transfer-market { padding: 20px; }
</style>
