<template>
  <div class="navbar">
    <el-menu mode="horizontal" :default-active="activeIndex" @select="handleSelect" background-color="#409EFF" text-color="#fff" active-text-color="#ffd04b">
      <el-menu-item index="title" disabled>
        <span style="font-size:18px;font-weight:bold;color:#fff!important">校园票务系统</span>
      </el-menu-item>
      <template v-if="user && user.role === 'BUYER'">
        <el-menu-item index="/events">活动列表</el-menu-item>
        <el-menu-item index="/my-orders">我的订单</el-menu-item>
        <el-menu-item index="/transfer-market">转让市场</el-menu-item>
        <el-menu-item index="/my-transfers">我的转让</el-menu-item>
      </template>
      <template v-if="user && user.role === 'ORGANIZER'">
        <el-menu-item index="/organizer/dashboard">活动管理</el-menu-item>
        <el-menu-item index="/organizer/event/create">发布活动</el-menu-item>
        <el-menu-item index="/organizer/checkin">签到验证</el-menu-item>
      </template>
      <el-menu-item index="logout" style="float:right">
        <span>{{ user ? user.username : '' }} | 退出</span>
      </el-menu-item>
    </el-menu>
  </div>
</template>

<script>
import api from '../api'

export default {
  name: 'Navbar',
  computed: {
    user() {
      const u = localStorage.getItem('user')
      return u ? JSON.parse(u) : null
    },
    activeIndex() {
      return this.$route.path
    }
  },
  methods: {
    handleSelect(index) {
      if (index === 'logout') {
        api.logout().catch(() => {})
        localStorage.removeItem('user')
        this.$router.push('/login')
      } else if (index !== 'title') {
        this.$router.push(index)
      }
    }
  }
}
</script>

<style scoped>
.navbar {
  margin-bottom: 20px;
}
</style>
