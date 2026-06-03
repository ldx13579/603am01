<template>
  <div class="event-form">
    <el-container>
      <el-main>
        <el-card>
          <h2>发布新活动</h2>
          <el-form :model="form" label-width="100px">
            <el-form-item label="活动名称">
              <el-input v-model="form.title" placeholder="请输入活动名称"></el-input>
            </el-form-item>
            <el-form-item label="活动描述">
              <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入活动描述"></el-input>
            </el-form-item>
            <el-form-item label="活动场地">
              <el-input v-model="form.venue" placeholder="请输入活动场地"></el-input>
            </el-form-item>
            <el-form-item label="活动时间">
              <el-date-picker v-model="form.eventTime" type="datetime" placeholder="选择活动时间" value-format="yyyy-MM-ddTHH:mm:ss"></el-date-picker>
            </el-form-item>

            <el-divider>票种设置</el-divider>

            <div v-for="(ticket, index) in form.ticketTypes" :key="index" style="margin-bottom:15px;padding:10px;background:#f9f9f9;border-radius:4px">
              <el-row :gutter="10">
                <el-col :span="6">
                  <el-input v-model="ticket.name" placeholder="票种名称"></el-input>
                </el-col>
                <el-col :span="6">
                  <el-input v-model="ticket.price" placeholder="价格" type="number">
                    <template slot="prepend">¥</template>
                  </el-input>
                </el-col>
                <el-col :span="6">
                  <el-input v-model="ticket.stock" placeholder="库存数量" type="number">
                    <template slot="append">张</template>
                  </el-input>
                </el-col>
                <el-col :span="6">
                  <el-button type="danger" icon="el-icon-delete" @click="removeTicket(index)" v-if="form.ticketTypes.length > 1"></el-button>
                </el-col>
              </el-row>
            </div>

            <el-button type="text" @click="addTicket" icon="el-icon-plus">添加票种</el-button>

            <el-form-item style="margin-top:20px">
              <el-button type="primary" @click="handleSubmit">发布活动</el-button>
              <el-button @click="$router.back()">取消</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'EventForm',
  data() {
    return {
      form: {
        title: '',
        description: '',
        venue: '',
        eventTime: '',
        ticketTypes: [
          { name: '', price: '', stock: '' }
        ]
      }
    }
  },
  methods: {
    addTicket() {
      this.form.ticketTypes.push({ name: '', price: '', stock: '' })
    },
    removeTicket(index) {
      this.form.ticketTypes.splice(index, 1)
    },
    async handleSubmit() {
      if (!this.form.title || !this.form.eventTime || !this.form.venue) {
        this.$message.warning('请填写完整活动信息')
        return
      }
      const user = JSON.parse(localStorage.getItem('user'))
      try {
        await api.createEvent({
          title: this.form.title,
          description: this.form.description,
          venue: this.form.venue,
          eventTime: this.form.eventTime,
          organizerId: user.id,
          ticketTypes: this.form.ticketTypes.map(t => ({
            name: t.name,
            price: Number(t.price),
            stock: Number(t.stock)
          }))
        })
        this.$message.success('活动发布成功')
        this.$router.push('/organizer/dashboard')
      } catch (e) {
        this.$message.error('发布失败: ' + (e.response ? e.response.data : e.message))
      }
    }
  }
}
</script>

<style scoped>
.event-form { padding: 20px; max-width: 800px; margin: 0 auto; }
</style>
