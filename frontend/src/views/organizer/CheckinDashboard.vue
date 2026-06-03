<template>
  <div class="checkin-dashboard">
    <el-card>
      <h2>签到数据看板</h2>
      <el-select v-model="selectedEventId" placeholder="选择活动" style="width:300px;margin-bottom:20px" @change="onEventChange">
        <el-option v-for="event in events" :key="event.id" :label="event.title" :value="event.id"></el-option>
      </el-select>

      <div v-if="selectedEventId" class="stats-container">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-number total">{{ stats.totalTickets }}</div>
              <div class="stat-label">总票数</div>
            </el-card>
          </el-col>
          <el-col :span="8">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-number checked">{{ stats.checkedInCount }}</div>
              <div class="stat-label">已签到</div>
            </el-card>
          </el-col>
          <el-col :span="8">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-number unchecked">{{ stats.notCheckedInCount }}</div>
              <div class="stat-label">未签到</div>
            </el-card>
          </el-col>
        </el-row>

        <el-card style="margin-top:20px">
          <div slot="header">签到进度</div>
          <el-progress :percentage="checkinPercentage" :stroke-width="20" :text-inside="true" status="success"></el-progress>
        </el-card>

        <div class="ws-status" :class="{ connected: wsConnected, reconnecting: reconnecting }">
          <span class="dot"></span>
          {{ wsConnected ? '实时连接中' : (reconnecting ? '重连中...' : '未连接') }}
        </div>
      </div>
    </el-card>
  </div>
</template>

<script>
import api from '../../api'
import wsService from '../../utils/websocket'

export default {
  name: 'CheckinDashboard',
  data() {
    return {
      events: [],
      selectedEventId: null,
      stats: { totalTickets: 0, checkedInCount: 0, notCheckedInCount: 0 },
      wsConnected: false,
      reconnecting: false,
      lastMessageId: null
    }
  },
  computed: {
    checkinPercentage() {
      if (this.stats.totalTickets === 0) return 0
      return Math.round((this.stats.checkedInCount / this.stats.totalTickets) * 100)
    }
  },
  async created() {
    await this.loadEvents()
    this.connectWebSocket()
  },
  beforeDestroy() {
    wsService.disconnect()
  },
  methods: {
    async loadEvents() {
      try {
        const user = JSON.parse(localStorage.getItem('user'))
        if (user && user.id) {
          const res = await api.getOrganizerEvents(user.id)
          this.events = res.data
        }
      } catch (e) {
        this.$message.error('加载活动列表失败')
      }
    },
    connectWebSocket() {
      wsService.onConnectionChange = (connected) => {
        this.wsConnected = connected
        this.reconnecting = !connected && !wsService.intentionalDisconnect
        if (connected && this.selectedEventId) {
          this.subscribeStats()
          this.fetchStats()
        }
      }
      const user = JSON.parse(localStorage.getItem('user'))
      const token = user ? user.token : null
      wsService.connect(token).then(() => {
        this.wsConnected = true
        if (this.selectedEventId) {
          this.subscribeStats()
        }
      }).catch(() => {
        this.wsConnected = false
        this.reconnecting = true
      })
    },
    subscribeStats() {
      const topic = '/topic/checkin-stats/' + this.selectedEventId
      wsService.subscribe(topic, (data) => {
        if (this.lastMessageId && data.messageId && data.messageId <= this.lastMessageId) {
          return
        }
        this.lastMessageId = data.messageId
        this.stats = data
        wsService.clearAckTimeout(data.messageId)
      })
    },
    async onEventChange() {
      Object.keys(wsService.subscriptions).forEach(topic => {
        wsService.unsubscribe(topic)
      })
      this.lastMessageId = null
      if (this.selectedEventId) {
        await this.fetchStats()
        if (this.wsConnected) {
          this.subscribeStats()
        }
      }
    },
    async fetchStats() {
      try {
        const res = await api.getCheckinStats(this.selectedEventId)
        this.stats = res.data
      } catch (e) {
        this.$message.error('加载签到统计失败')
      }
    }
  }
}
</script>

<style scoped>
.checkin-dashboard { padding: 20px; max-width: 900px; margin: 0 auto; }
.stats-container { margin-top: 10px; }
.stat-card { text-align: center; padding: 20px 0; }
.stat-number { font-size: 36px; font-weight: bold; }
.stat-number.total { color: #409EFF; }
.stat-number.checked { color: #67C23A; }
.stat-number.unchecked { color: #F56C6C; }
.stat-label { color: #666; margin-top: 8px; font-size: 14px; }
.ws-status { margin-top: 15px; font-size: 12px; color: #999; display: flex; align-items: center; }
.ws-status .dot { width: 8px; height: 8px; border-radius: 50%; background: #ccc; margin-right: 6px; }
.ws-status.connected .dot { background: #67C23A; }
.ws-status.reconnecting .dot { background: #E6A23C; animation: pulse 1.5s infinite; }
@keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.3; } }
</style>
