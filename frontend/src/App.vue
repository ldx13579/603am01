<template>
  <div id="app">
    <navbar v-if="currentUser"></navbar>
    <router-view></router-view>
  </div>
</template>

<script>
import Navbar from './components/Navbar.vue'
import ws from './utils/websocket'

export default {
  name: 'App',
  components: { Navbar },
  computed: {
    currentUser() {
      const user = localStorage.getItem('user')
      return user ? JSON.parse(user) : null
    }
  },
  watch: {
    currentUser(newVal, oldVal) {
      if (newVal && !oldVal) {
        this.setupNotifications()
      } else if (!newVal && oldVal) {
        ws.disconnect()
      }
    }
  },
  mounted() {
    if (this.currentUser) {
      this.setupNotifications()
    }
  },
  methods: {
    setupNotifications() {
      const user = this.currentUser
      if (!user) return
      ws.connect(user.token).then(() => {
        ws.subscribe('/topic/user-notify/' + user.userId, (data) => {
          this.$notify({
            title: data.title || '系统通知',
            message: data.message,
            type: this.getNotifyType(data.type),
            duration: 6000
          })
        })
      }).catch(() => {})
    },
    getNotifyType(type) {
      if (type === 'BLACKLIST_LIFTED' || type === 'TRANSFER_BOUGHT') return 'success'
      if (type === 'BLACKLIST_APPLIED') return 'warning'
      if (type === 'TRANSFER_SOLD') return 'info'
      return 'info'
    }
  },
  beforeDestroy() {
    ws.disconnect()
  }
}
</script>

<style>
body {
  margin: 0;
  font-family: 'Microsoft YaHei', sans-serif;
  background: #f5f7fa;
}
#app {
  min-height: 100vh;
}
</style>
