<template>
  <div class="event-list">
    <el-container>
      <el-main>
        <h2>活动列表</h2>
        <el-row :gutter="20">
          <el-col :span="8" v-for="event in events" :key="event.id" style="margin-bottom:20px">
            <el-card shadow="hover" class="event-card" @click.native="goDetail(event.id)">
              <h3>{{ event.title }}</h3>
              <p><i class="el-icon-time"></i> {{ formatTime(event.eventTime) }}</p>
              <p><i class="el-icon-location"></i> {{ event.venue }}</p>
              <p class="desc">{{ event.description }}</p>
              <el-tag type="success" size="small">{{ event.status === 'PUBLISHED' ? '售票中' : '已取消' }}</el-tag>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-if="events.length === 0" description="暂无活动"></el-empty>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'EventList',
  data() {
    return { events: [] }
  },
  created() {
    this.loadEvents()
  },
  methods: {
    async loadEvents() {
      const res = await api.getEvents()
      this.events = res.data
    },
    goDetail(id) {
      this.$router.push(`/events/${id}`)
    },
    formatTime(time) {
      if (!time) return ''
      return time.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.event-list { padding: 20px; }
.event-card { cursor: pointer; min-height: 180px; }
.event-card h3 { margin: 0 0 10px; color: #409EFF; }
.desc { color: #666; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
