import SockJS from 'sockjs-client'
import Stomp from 'stompjs'

class WebSocketService {
  constructor() {
    this.stompClient = null
    this.connected = false
    this.subscriptions = {}
    this.token = null
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 10
    this.baseDelay = 1000
    this.maxDelay = 30000
    this.reconnectTimer = null
    this.intentionalDisconnect = false
    this.pendingSubscriptions = []
    this.ackTimeouts = {}
    this.ackTimeoutMs = 5000
    this.onConnectionChange = null
  }

  connect(token) {
    this.token = token
    this.intentionalDisconnect = false
    return this._doConnect()
  }

  _doConnect() {
    return new Promise((resolve, reject) => {
      const socket = new SockJS('/ws')
      this.stompClient = Stomp.over(socket)
      this.stompClient.debug = null

      const headers = this.token ? { Authorization: 'Bearer ' + this.token } : {}
      this.stompClient.connect(headers, () => {
        this.connected = true
        this.reconnectAttempts = 0
        if (this.onConnectionChange) this.onConnectionChange(true)
        this.pendingSubscriptions.forEach(({ topic, callback }) => {
          this._doSubscribe(topic, callback)
        })
        resolve()
      }, (error) => {
        this.connected = false
        if (this.onConnectionChange) this.onConnectionChange(false)
        if (!this.intentionalDisconnect) {
          this._scheduleReconnect()
        }
        reject(error)
      })
    })
  }

  _scheduleReconnect() {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.warn('[WS] Max reconnect attempts reached, giving up')
      return
    }
    const delay = Math.min(
      this.baseDelay * Math.pow(2, this.reconnectAttempts),
      this.maxDelay
    )
    const jitter = delay * (0.5 + Math.random() * 0.5)
    this.reconnectAttempts++
    console.info(`[WS] Reconnecting in ${Math.round(jitter)}ms (attempt ${this.reconnectAttempts})`)
    this.reconnectTimer = setTimeout(() => {
      this._doConnect().catch(() => {})
    }, jitter)
  }

  subscribe(topic, callback) {
    this.pendingSubscriptions = this.pendingSubscriptions.filter(s => s.topic !== topic)
    this.pendingSubscriptions.push({ topic, callback })
    if (this.stompClient && this.connected) {
      this._doSubscribe(topic, callback)
    }
  }

  _doSubscribe(topic, callback) {
    if (this.subscriptions[topic]) {
      this.subscriptions[topic].unsubscribe()
    }
    this.subscriptions[topic] = this.stompClient.subscribe(topic, (message) => {
      const data = JSON.parse(message.body)
      callback(data)
      this._sendAck(data.messageId)
    })
  }

  _sendAck(messageId) {
    if (!messageId || !this.stompClient || !this.connected) return
    try {
      this.stompClient.send('/app/checkin-ack', {}, JSON.stringify({ messageId }))
    } catch (e) {
      // ignore ack send failure
    }
  }

  scheduleAckTimeout(messageId, fallbackFn) {
    if (this.ackTimeouts[messageId]) {
      clearTimeout(this.ackTimeouts[messageId])
    }
    this.ackTimeouts[messageId] = setTimeout(() => {
      delete this.ackTimeouts[messageId]
      if (fallbackFn) fallbackFn()
    }, this.ackTimeoutMs)
  }

  clearAckTimeout(messageId) {
    if (this.ackTimeouts[messageId]) {
      clearTimeout(this.ackTimeouts[messageId])
      delete this.ackTimeouts[messageId]
    }
  }

  unsubscribe(topic) {
    if (this.subscriptions[topic]) {
      this.subscriptions[topic].unsubscribe()
      delete this.subscriptions[topic]
    }
    this.pendingSubscriptions = this.pendingSubscriptions.filter(s => s.topic !== topic)
  }

  disconnect() {
    this.intentionalDisconnect = true
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    Object.keys(this.ackTimeouts).forEach(id => {
      clearTimeout(this.ackTimeouts[id])
    })
    this.ackTimeouts = {}
    if (this.stompClient) {
      this.stompClient.disconnect()
      this.connected = false
      this.subscriptions = {}
      this.pendingSubscriptions = []
    }
    if (this.onConnectionChange) this.onConnectionChange(false)
  }

  resetReconnect() {
    this.reconnectAttempts = 0
  }
}

export default new WebSocketService()
