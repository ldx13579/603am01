<template>
  <div class="event-manage">
    <el-container>
      <el-main>
        <el-card v-if="event">
          <h2>{{ event.title }} - 活动管理</h2>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="活动时间">{{ formatTime(event.eventTime) }}</el-descriptions-item>
            <el-descriptions-item label="活动场地">{{ event.venue }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="event.status === 'PUBLISHED' ? 'success' : 'danger'">
                {{ event.status === 'PUBLISHED' ? '已发布' : '已取消' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>

          <h3 style="margin-top:20px">票种信息</h3>
          <el-table :data="ticketTypes" style="width:100%">
            <el-table-column prop="name" label="票种"></el-table-column>
            <el-table-column label="价格">
              <template slot-scope="scope">¥{{ scope.row.price }}</template>
            </el-table-column>
            <el-table-column prop="stock" label="剩余库存"></el-table-column>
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
  name: 'EventManage',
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
      this.ticketTypes = ticketRes.data
    },
    formatTime(time) {
      if (!time) return ''
      return time.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.event-manage { padding: 20px; max-width: 800px; margin: 0 auto; }
</style>
