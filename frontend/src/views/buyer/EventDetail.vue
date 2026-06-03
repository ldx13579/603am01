<template>
  <div class="event-detail" v-if="event">
    <el-container>
      <el-main>
        <el-card>
          <h2>{{ event.title }}</h2>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="活动时间">{{ formatTime(event.eventTime) }}</el-descriptions-item>
            <el-descriptions-item label="活动场地">{{ event.venue }}</el-descriptions-item>
            <el-descriptions-item label="活动状态">
              <el-tag :type="event.status === 'PUBLISHED' ? 'success' : 'danger'">
                {{ event.status === 'PUBLISHED' ? '售票中' : '已取消' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
          <p style="margin-top:15px;color:#666">{{ event.description }}</p>
        </el-card>

        <el-card style="margin-top:20px">
          <h3>选择票种</h3>
          <el-table :data="ticketTypes" style="width:100%">
            <el-table-column prop="name" label="票种名称"></el-table-column>
            <el-table-column label="价格">
              <template slot-scope="scope">
                <span style="color:#f56c6c;font-weight:bold">¥{{ scope.row.price }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="stock" label="剩余库存"></el-table-column>
            <el-table-column label="数量" width="180">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.buyCount" :min="1" :max="scope.row.stock" size="small"></el-input-number>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template slot-scope="scope">
                <el-button type="primary" size="small" @click="buyTicket(scope.row)" :disabled="scope.row.stock === 0">
                  {{ scope.row.stock === 0 ? '已售罄' : '购买' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-button style="margin-top:15px" @click="$router.back()">返回</el-button>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'EventDetail',
  data() {
    return {
      event: null,
      ticketTypes: []
    }
  },
  created() {
    this.loadEvent()
  },
  methods: {
    async loadEvent() {
      const id = this.$route.params.id
      const res = await api.getEvent(id)
      this.event = res.data
      const ticketRes = await api.getTicketTypes(id)
      this.ticketTypes = ticketRes.data.map(t => ({ ...t, buyCount: 1 }))
    },
    async buyTicket(ticket) {
      const user = JSON.parse(localStorage.getItem('user'))
      try {
        const res = await api.createOrder({
          userId: user.id,
          ticketTypeId: ticket.id,
          quantity: ticket.buyCount
        })
        this.$message.success('下单成功，请尽快支付')
        this.$router.push(`/payment/${res.data.orderNo}`)
      } catch (e) {
        this.$message.error(e.response ? e.response.data : '下单失败')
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
.event-detail { padding: 20px; max-width: 900px; margin: 0 auto; }
</style>
