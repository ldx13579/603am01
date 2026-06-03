import Vue from 'vue'
import VueRouter from 'vue-router'
import Login from '../views/Login.vue'
import EventList from '../views/buyer/EventList.vue'
import EventDetail from '../views/buyer/EventDetail.vue'
import MyOrders from '../views/buyer/MyOrders.vue'
import Payment from '../views/buyer/Payment.vue'
import TransferMarket from '../views/buyer/TransferMarket.vue'
import MyTransfers from '../views/buyer/MyTransfers.vue'
import Dashboard from '../views/organizer/Dashboard.vue'
import EventForm from '../views/organizer/EventForm.vue'
import EventManage from '../views/organizer/EventManage.vue'
import CheckinScan from '../views/organizer/CheckinScan.vue'
import CheckinDashboard from '../views/organizer/CheckinDashboard.vue'

Vue.use(VueRouter)

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: Login },
  { path: '/events', component: EventList },
  { path: '/events/:id', component: EventDetail },
  { path: '/my-orders', component: MyOrders },
  { path: '/payment/:orderNo', component: Payment },
  { path: '/transfer-market', component: TransferMarket },
  { path: '/my-transfers', component: MyTransfers },
  { path: '/organizer/dashboard', component: Dashboard },
  { path: '/organizer/event/create', component: EventForm },
  { path: '/organizer/event/:id/manage', component: EventManage },
  { path: '/organizer/checkin', component: CheckinScan },
  { path: '/organizer/checkin-dashboard', component: CheckinDashboard }
]

const router = new VueRouter({
  routes
})

router.beforeEach((to, from, next) => {
  const user = localStorage.getItem('user')
  if (to.path !== '/login' && !user) {
    next('/login')
  } else {
    next()
  }
})

export default router
