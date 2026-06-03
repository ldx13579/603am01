import SockJS from 'sockjs-client'
import Stomp from 'stompjs'

class WebSocketService {
  constructor() {
    this.stompClient = null
    this.connected = false
    this.subscriptions = {}
    this.token = null
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 15
    this.baseDelay = 1000
    this.maxDelay = 30000
    this.reconnectTimer = null
    this.intentionalDisconnect = false
    this.pendingSubscriptions = []
    this.ackTimeouts = {}
    this.ackTimeoutMs = 5000
    this.onConnectionChange = null
    this.heartbeatTimer = null
    this.heartbeatInterval = 10000
    this.lastMessageTime = 0
    this.missedMessages = []
    this.connectionState = 'DISCONNECTED' // DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING
  }

  connect(token) {
    this.token = token
    this.intentionalDisconnect = false
    this.connectionState = 'CONNECTING'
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
        this.connectionState = 'CONNECTED'
        this.reconnectAttempts = 0
        this.lastMessageTime = Date.now()
        if (this.onConnectionChange) this.onConnectionChange(true)
        this._startHeartbeatMonitor()
        this.pendingSubscriptions.forEach(({ topic, callback }) => {
          this._doSubscribe(topic, callback)
        })
        this._flushMissedMessages()
        resolve()
      }, (error) => {
        this.connected = false
        this.connectionState = 'DISCONNECTED'
        if (this.onConnectionChange) this.onConnectionChange(false)
        this._stopHeartbeatMonitor()
        if (!this.intentionalDisconnect) {
          this._scheduleReconnect()
        }
        reject(error)
      })

      socket.onclose = () => {
        if (!this.intentionalDisconnect && this.connected) {
          this.connected = false
          this.connectionState = 'RECONNECTING'
          if (this.onConnectionChange) this.onConnectionChange(false)
          this._stopHeartbeatMonitor()
          console.info('[WS] Connection lost, initiating progressive reconnection')
          this._scheduleReconnect()
        }
      }
    })
  }

  _startHeartbeatMonitor() {
    this._stopHeartbeatMonitor()
    this.heartbeatTimer = setInterval(() => {
      if (!this.connected) return
      const elapsed = Date.now() - this.lastMessageTime
      if (elapsed > this.heartbeatInterval * 3) {
        console.warn('[WS] Heartbeat timeout detected, triggering reconnect')
        this._handleDisconnection()
      }
    }, this.heartbeatInterval)
  }

  _stopHeartbeatMonitor() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  _handleDisconnection() {
    this.connected = false
    this.connectionState = 'RECONNECTING'
    if (this.onConnectionChange) this.onConnectionChange(false)
    this._stopHeartbeatMonitor()
    if (this.stompClient) {
      try { this.stompClient.disconnect() } catch (e) { /* ignore */ }
    }
    this._scheduleReconnect()
  }

  _scheduleReconnect() {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.warn('[WS] Max reconnect attempts (' + this.maxReconnectAttempts + ') reached')
      this.connectionState = 'DISCONNECTED'
      // Auto-reset after cooldown to allow future reconnection
      setTimeout(() => {
        if (!this.intentionalDisconnect) {
          console.info('[WS] Cooldown expired, resetting reconnect counter')
          this.reconnectAttempts = 0
          this._scheduleReconnect()
        }
      }, 60000)
      return
    }
    const delay = Math.min(
      this.baseDelay * Math.pow(2, this.reconnectAttempts),
      this.maxDelay
    )
    const jitter = delay * (0.5 + Math.random() * 0.5)
    this.reconnectAttempts++
    this.connectionState = 'RECONNECTING'
    console.info(`[WS] Reconnect attempt ${this.reconnectAttempts}/${this.maxReconnectAttempts} in ${Math.round(jitter)}ms`)
    this.reconnectTimer = setTimeout(() => {
      this._doConnect().catch(() => {})
    }, jitter)
  }

  _flushMissedMessages() {
    if (this.missedMessages.length > 0) {
      console.info(`[WS] Flushing ${this.missedMessages.length} buffered messages`)
      const messages = [...this.missedMessages]
      this.missedMessages = []
      messages.forEach(msg => {
        try {
          if (this.stompClient && this.connected) {
            this.stompClient.send(msg.destination, msg.headers, msg.body)
          }
        } catch (e) {
          this.missedMessages.push(msg)
        }
      })
    }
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
      this.lastMessageTime = Date.now()
      const data = JSON.parse(message.body)
      callback(data)
      this._sendAck(data.messageId)
    })
  }

  _sendAck(messageId) {
    if (!messageId) return
    const payload = JSON.stringify({ messageId })
    if (!this.stompClient || !this.connected) {
      this.missedMessages.push({
        destination: '/app/checkin-ack',
        headers: {},
        body: payload
      })
      return
    }
    try {
      this.stompClient.send('/app/checkin-ack', {}, payload)
    } catch (e) {
      this.missedMessages.push({
        destination: '/app/checkin-ack',
        headers: {},
        body: payload
      })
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
    this._stopHeartbeatMonitor()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    Object.keys(this.ackTimeouts).forEach(id => {
      clearTimeout(this.ackTimeouts[id])
    })
    this.ackTimeouts = {}
    this.missedMessages = []
    if (this.stompClient) {
      try { this.stompClient.disconnect() } catch (e) { /* ignore */ }
      this.connected = false
      this.connectionState = 'DISCONNECTED'
      this.subscriptions = {}
      this.pendingSubscriptions = []
    }
    if (this.onConnectionChange) this.onConnectionChange(false)
  }

  resetReconnect() {
    this.reconnectAttempts = 0
  }

  getState() {
    return this.connectionState
  }
}

export default new WebSocketService()
