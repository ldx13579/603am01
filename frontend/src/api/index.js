import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

export default {
  login(username, password) {
    return api.post('/auth/login', { username, password })
  },
  register(data) {
    return api.post('/auth/register', data)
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
  getUserOrders(userId) {
    return api.get(`/orders/user/${userId}`)
  },
  getOrder(orderNo) {
    return api.get(`/orders/${orderNo}`)
  },
  simulatePay(orderNo) {
    return api.post('/payment/pay', { orderNo })
  },
  checkin(orderNo) {
    return api.post('/checkin', { orderNo })
  }
}
