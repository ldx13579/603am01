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
      result: null
    }
  },
  methods: {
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
