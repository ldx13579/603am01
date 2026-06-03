<template>
  <div id="app">
    <navbar v-if="currentUser"></navbar>
    <router-view></router-view>
  </div>
</template>

<script>
import Navbar from './components/Navbar.vue'
import ws from './utils/websocket'
import api from './api'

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

      this.syncUnreadNotifications()

      ws.onConnectionChange = (connected) => {
        if (connected) {
          this.syncUnreadNotifications()
        }
      }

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
    async syncUnreadNotifications() {
      try {
        const res = await api.getUnreadNotifications()
        const notifications = res.data.notifications || []
        if (notifications.length > 0) {
          notifications.forEach(n => {
            this.$notify({
              title: n.title || '系统通知',
              message: n.message,
              type: this.getNotifyType(n.type),
              duration: 8000
            })
          })
          const ids = notifications.map(n => n.id)
          await api.markNotificationsRead(ids)
        }
      } catch (e) {
        // silent fail on sync
      }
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
