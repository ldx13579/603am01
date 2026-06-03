<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2 style="text-align:center;color:#409EFF">校园活动电子票务系统</h2>
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="请输入用户名"></el-input>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" @keyup.enter.native="handleLogin"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleLogin" style="width:100%">登录</el-button>
        </el-form-item>
      </el-form>
      <div style="text-align:center;color:#999;font-size:12px;margin-top:10px">
        <p>演示账号：</p>
        <p>主办方: organizer1 / 123456</p>
        <p>购票者: buyer1 / 123456</p>
      </div>
    </el-card>
  </div>
</template>

<script>
import api from '../api'

export default {
  name: 'Login',
  data() {
    return {
      form: { username: '', password: '' }
    }
  },
  methods: {
    async handleLogin() {
      if (!this.form.username || !this.form.password) {
        this.$message.warning('请输入用户名和密码')
        return
      }
      try {
        const res = await api.login(this.form.username, this.form.password)
        localStorage.setItem('user', JSON.stringify(res.data))
        this.$message.success('登录成功')
        if (res.data.role === 'ORGANIZER') {
          this.$router.push('/organizer/dashboard')
        } else {
          this.$router.push('/events')
        }
      } catch (e) {
        this.$message.error('用户名或密码错误')
      }
    }
  }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 400px;
}
</style>
