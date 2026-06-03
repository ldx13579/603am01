import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

api.interceptors.request.use(config => {
  const user = localStorage.getItem('user')
  if (user) {
    const { token } = JSON.parse(user)
    if (token) {
      config.headers['Authorization'] = 'Bearer ' + token
    }
  }
  return config
})

let isRefreshing = false
let pendingRequests = []

api.interceptors.response.use(
  response => response,
  async error => {
    const originalRequest = error.config
    if (error.response && error.response.status === 401 && !originalRequest._retry) {
      if (originalRequest.url === '/auth/refresh') {
        localStorage.removeItem('user')
        window.location.href = '/#/login'
        return Promise.reject(error)
      }
      originalRequest._retry = true
      if (!isRefreshing) {
        isRefreshing = true
        try {
          const res = await api.post('/auth/refresh')
          const newToken = res.data.token
          const user = JSON.parse(localStorage.getItem('user'))
          user.token = newToken
          localStorage.setItem('user', JSON.stringify(user))
          pendingRequests.forEach(cb => cb(newToken))
          pendingRequests = []
          originalRequest.headers['Authorization'] = 'Bearer ' + newToken
          return api(originalRequest)
        } catch (e) {
          localStorage.removeItem('user')
          window.location.href = '/#/login'
          return Promise.reject(e)
        } finally {
          isRefreshing = false
        }
      } else {
        return new Promise(resolve => {
          pendingRequests.push(token => {
            originalRequest.headers['Authorization'] = 'Bearer ' + token
            resolve(api(originalRequest))
          })
        })
      }
    }
    return Promise.reject(error)
  }
)

export default {
  login(username, password) {
    return api.post('/auth/login', { username, password })
  },
  register(data) {
    return api.post('/auth/register', data)
  },
  logout() {
    return api.post('/auth/logout')
  },
  refreshToken() {
    return api.post('/auth/refresh')
  },
  getEvents() {
    return api.get('/events')
  },
  getEvent(id) {
    return api.get(`/events/${id}`)
  },
  getTicketTypes(eventId) {
    return api.get(`/events/${eventId}/tickets`)
  },
  getOrganizerEvents(organizerId) {
    return api.get(`/events/organizer/${organizerId}`)
  },
  createEvent(data) {
    return api.post('/events', data)
  },
  cancelEvent(id) {
    return api.put(`/events/${id}/cancel`)
  },
  createOrder(data) {
    return api.post('/orders', data)
  },
  getMyOrders() {
    return api.get('/orders/my')
  },
  getOrder(orderNo) {
    return api.get(`/orders/${orderNo}`)
  },
  cancelOrder(orderNo) {
    return api.put(`/orders/${orderNo}/cancel`)
  },
  simulatePay(orderNo) {
    return api.post('/payment/pay', { orderNo })
  },
  checkin(orderNo) {
    return api.post('/checkin', { orderNo })
  },
  getCheckinStats(eventId) {
    return api.get(`/checkin/stats/${eventId}`)
  },
  getTransferMarket() {
    return api.get('/transfer/market')
  },
  getMyTransfers() {
    return api.get('/transfer/my')
  },
  createTransferListing(orderId, askingPrice) {
    return api.post('/transfer/list', { orderId, askingPrice })
  },
  buyTransferListing(listingId) {
    return api.post(`/transfer/buy/${listingId}`)
  },
  cancelTransferListing(listingId) {
    return api.put(`/transfer/${listingId}/cancel`)
  },
  getBlacklistStatus() {
    return api.get('/blacklist/status')
  },
  getCaptcha() {
    return api.post('/blacklist/captcha')
  },
  verifyCaptcha(captchaId, answer) {
    return api.post('/blacklist/verify', { captchaId, answer })
  },
  getMyRiskAssessment() {
    return api.get('/risk/assess')
  },
  getMyAuditLogs() {
    return api.get('/audit/my')
  },
  getUnreadNotifications() {
    return api.get('/notifications/unread')
  },
  markNotificationsRead(ids) {
    return api.post('/notifications/mark-read', { ids })
  },
  markAllNotificationsRead() {
    return api.post('/notifications/mark-all-read')
  },
  claimCoupon(eventId) {
    return api.post('/coupons/claim', { eventId })
  },
  getMyCoupons() {
    return api.get('/coupons/my')
  },
  checkCouponAvailable(eventId) {
    return api.get(`/coupons/available/${eventId}`)
  }
}
