<template>
  <div class="checkin-scan">
    <el-container>
      <el-main>
        <el-card>
          <h2>签到验证</h2>
          <p style="color:#666">输入订单号（模拟扫描二维码）进行签到验证</p>
          <el-input v-model="orderNo" placeholder="请输入或扫描订单号" style="width:400px;margin-right:10px" @keyup.enter.native="handleCheckin">
            <el-button slot="append" type="primary" @click="handleCheckin">验证签到</el-button>
          </el-input>

          <div v-if="result" style="margin-top:20px">
            <el-alert :title="result.message" :type="result.type" show-icon :closable="false"></el-alert>
            <el-descriptions v-if="result.data" :column="1" border style="margin-top:10px">
              <el-descriptions-item label="签到时间">{{ formatTime(result.data.checkinTime) }}</el-descriptions-item>
              <el-descriptions-item label="订单ID">{{ result.data.orderId }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>

        <el-card style="margin-top:20px">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span style="font-size:14px;color:#666">
              今日签到: <b style="color:#67C23A">{{ stats.checkedInCount }}</b> / {{ stats.totalTickets }}
            </span>
            <el-button type="text" @click="$router.push('/organizer/checkin-dashboard')">查看数据看板 →</el-button>
          </div>
        </el-card>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'CheckinScan',
  data() {
    return {
      orderNo: '',
      result: null,
      stats: { totalTickets: 0, checkedInCount: 0, notCheckedInCount: 0 },
      selectedEventId: null
    }
  },
  async created() {
    await this.loadFirstEventStats()
  },
  methods: {
    async loadFirstEventStats() {
      try {
        const user = JSON.parse(localStorage.getItem('user'))
        if (user && user.id) {
          const res = await api.getOrganizerEvents(user.id)
          if (res.data && res.data.length > 0) {
            this.selectedEventId = res.data[0].id
            const statsRes = await api.getCheckinStats(this.selectedEventId)
            this.stats = statsRes.data
          }
        }
      } catch (e) {
        // silently fail
      }
    },
    async handleCheckin() {
      if (!this.orderNo.trim()) {
        this.$message.warning('请输入订单号')
        return
      }
      try {
        const res = await api.checkin(this.orderNo.trim())
        this.result = {
          type: 'success',
          message: '签到成功！',
          data: res.data
        }
        if (this.selectedEventId) {
          const statsRes = await api.getCheckinStats(this.selectedEventId)
          this.stats = statsRes.data
        }
      } catch (e) {
        this.result = {
          type: 'error',
          message: e.response ? e.response.data : '签到失败',
          data: null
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
.checkin-scan { padding: 20px; max-width: 700px; margin: 0 auto; }
</style>
