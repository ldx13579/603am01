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

api.interceptors.response.use(
  response => response,
  error => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('user')
      window.location.href = '/#/login'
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
  }
}
