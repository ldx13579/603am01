<template>
  <div class="dashboard">
    <el-container>
      <el-main>
        <h2>活动管理</h2>
        <el-button type="primary" @click="$router.push('/organizer/event/create')" style="margin-bottom:20px">
          <i class="el-icon-plus"></i> 发布新活动
        </el-button>
        <el-table :data="events" style="width:100%" stripe>
          <el-table-column prop="title" label="活动名称"></el-table-column>
          <el-table-column label="活动时间" width="180">
            <template slot-scope="scope">{{ formatTime(scope.row.eventTime) }}</template>
          </el-table-column>
          <el-table-column prop="venue" label="场地" width="150"></el-table-column>
          <el-table-column label="状态" width="100">
            <template slot-scope="scope">
              <el-tag :type="scope.row.status === 'PUBLISHED' ? 'success' : 'danger'" size="small">
                {{ scope.row.status === 'PUBLISHED' ? '已发布' : '已取消' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200">
            <template slot-scope="scope">
              <el-button size="mini" @click="$router.push(`/organizer/event/${scope.row.id}/manage`)">管理</el-button>
              <el-button size="mini" type="danger" @click="handleCancel(scope.row)" v-if="scope.row.status === 'PUBLISHED'">取消</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="events.length === 0" description="暂无活动"></el-empty>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'Dashboard',
  data() {
    return { events: [] }
  },
  created() {
    this.loadEvents()
  },
  methods: {
    async loadEvents() {
      const user = JSON.parse(localStorage.getItem('user'))
      const res = await api.getOrganizerEvents(user.id)
      this.events = res.data
    },
    async handleCancel(event) {
      try {
        await this.$confirm('确定要取消该活动吗？', '提示', { type: 'warning' })
        await api.cancelEvent(event.id)
        this.$message.success('活动已取消')
        this.loadEvents()
      } catch (e) {
        // user cancelled confirm dialog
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
.dashboard { padding: 20px; }
</style>
