import SockJS from 'sockjs-client'
import Stomp from 'stompjs'

class WebSocketService {
  constructor() {
    this.stompClient = null
    this.connected = false
    this.subscriptions = {}
  }

  connect(token) {
    return new Promise((resolve, reject) => {
      const socket = new SockJS('/ws')
      this.stompClient = Stomp.over(socket)
      this.stompClient.debug = null

      const headers = token ? { Authorization: 'Bearer ' + token } : {}
      this.stompClient.connect(headers, () => {
        this.connected = true
        resolve()
      }, (error) => {
        this.connected = false
        reject(error)
      })
    })
  }

  subscribe(topic, callback) {
    if (this.stompClient && this.connected) {
      this.subscriptions[topic] = this.stompClient.subscribe(topic, (message) => {
        callback(JSON.parse(message.body))
      })
    }
  }

  unsubscribe(topic) {
    if (this.subscriptions[topic]) {
      this.subscriptions[topic].unsubscribe()
      delete this.subscriptions[topic]
    }
  }

  disconnect() {
    if (this.stompClient) {
      this.stompClient.disconnect()
      this.connected = false
      this.subscriptions = {}
    }
  }
}

export default new WebSocketService()
