<template>
  <div class="event-detail" v-if="event">
    <el-container>
      <el-main>
        <el-card>
          <h2>{{ event.title }}</h2>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="活动时间">{{ formatTime(event.eventTime) }}</el-descriptions-item>
            <el-descriptions-item label="活动场地">{{ event.venue }}</el-descriptions-item>
            <el-descriptions-item label="活动状态">
              <el-tag :type="event.status === 'PUBLISHED' ? 'success' : 'danger'">
                {{ event.status === 'PUBLISHED' ? '售票中' : '已取消' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
          <p style="margin-top:15px;color:#666">{{ event.description }}</p>
        </el-card>

        <el-card style="margin-top:20px">
          <div slot="header" style="display:flex;align-items:center;justify-content:space-between">
            <span style="font-weight:bold">活动直播</span>
            <div>
              <el-tag v-if="liveStreamActive" type="danger" effect="dark" size="small">LIVE</el-tag>
              <el-switch v-model="liveStreamActive" active-text="开启" inactive-text="关闭" style="margin-left:10px"></el-switch>
            </div>
          </div>
          <div v-if="liveStreamActive" class="live-stream-container">
            <iframe
              width="100%"
              height="400"
              src="https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=0"
              frameborder="0"
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
              allowfullscreen
            ></iframe>
          </div>
          <div v-else style="text-align:center;padding:60px 0;color:#999">
            <i class="el-icon-video-camera" style="font-size:48px"></i>
            <p>直播未开启</p>
          </div>
          <!-- 随时可领取的优惠券入口 -->
          <div class="coupon-banner" v-if="event.status === 'PUBLISHED'">
            <div class="coupon-banner-inner">
              <i class="el-icon-present" style="font-size:20px;color:#E6A23C;margin-right:8px"></i>
              <span v-if="!couponClaimed">活动专属优惠券：满100减10元</span>
              <span v-else style="color:#67C23A"><i class="el-icon-success"></i> 优惠券已领取</span>
              <el-button
                v-if="!couponClaimed"
                type="warning"
                size="mini"
                @click="claimCoupon"
                :loading="claimLoading"
                style="margin-left:12px"
              >立即领取</el-button>
            </div>
          </div>
        </el-card>

        <el-card style="margin-top:20px">
          <h3>选择票种</h3>
          <el-table :data="ticketTypes" style="width:100%">
            <el-table-column prop="name" label="票种名称"></el-table-column>
            <el-table-column label="价格">
              <template slot-scope="scope">
                <span style="color:#f56c6c;font-weight:bold">¥{{ scope.row.price }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="stock" label="剩余库存"></el-table-column>
            <el-table-column label="数量" width="180">
              <template slot-scope="scope">
                <el-input-number v-model="scope.row.buyCount" :min="1" :max="scope.row.stock" size="small"></el-input-number>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template slot-scope="scope">
                <el-button type="primary" size="small" @click="buyTicket(scope.row)" :disabled="scope.row.stock === 0">
                  {{ scope.row.stock === 0 ? '已售罄' : '购买' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-button style="margin-top:15px" @click="$router.back()">返回</el-button>

        <el-dialog title="安全验证" :visible.sync="verifyVisible" width="400px" :close-on-click-modal="false">
          <el-alert type="warning" :closable="false" style="margin-bottom:15px">
            您的账号因多次取消订单已被限制购票，请完成以下验证。
          </el-alert>
          <el-form v-if="captcha">
            <el-form-item label="验证题目">
              <span style="font-size:18px;font-weight:bold">{{ captcha.question }}</span>
            </el-form-item>
            <el-form-item label="您的答案">
              <el-input v-model="captchaAnswer" placeholder="请输入计算结果" @keyup.enter.native="submitVerify"></el-input>
            </el-form-item>
          </el-form>
          <span slot="footer">
            <el-button @click="verifyVisible = false">取消</el-button>
            <el-button type="primary" @click="submitVerify">提交验证</el-button>
          </span>
        </el-dialog>

        <el-dialog title="直播专属优惠券" :visible.sync="showCouponPopup" width="380px">
          <div style="text-align:center;padding:20px 0">
            <i class="el-icon-present" style="font-size:56px;color:#E6A23C"></i>
            <h3 style="margin:15px 0 5px">观看直播领取活动优惠券!</h3>
            <p style="color:#666;font-size:14px">满100减10元 限时优惠</p>
            <p v-if="couponClaimed" style="color:#67C23A;margin-top:10px">
              <i class="el-icon-success"></i> 已领取
            </p>
          </div>
          <span slot="footer" style="text-align:center;display:block">
            <el-button v-if="!couponClaimed" type="warning" @click="claimCoupon" :loading="claimLoading">立即领取</el-button>
            <el-button v-else @click="showCouponPopup = false">关闭</el-button>
          </span>
        </el-dialog>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import api from '../../api'

export default {
  name: 'EventDetail',
  data() {
    return {
      event: null,
      ticketTypes: [],
      verifyVisible: false,
      captcha: null,
      captchaAnswer: '',
      liveStreamActive: false,
      showCouponPopup: false,
      couponClaimed: false,
      claimLoading: false,
      couponTimer: null
    }
  },
  watch: {
    liveStreamActive(val) {
      if (val) {
        this.startCouponTimer()
      } else {
        this.stopCouponTimer()
      }
    }
  },
  created() {
    this.loadEvent()
    this.checkCouponStatus()
  },
  beforeDestroy() {
    this.stopCouponTimer()
  },
  methods: {
    async loadEvent() {
      const id = this.$route.params.id
      const res = await api.getEvent(id)
      this.event = res.data
      const ticketRes = await api.getTicketTypes(id)
      this.ticketTypes = ticketRes.data.map(t => ({ ...t, buyCount: 1 }))
    },
    async checkCouponStatus() {
      try {
        const res = await api.checkCouponAvailable(this.$route.params.id)
        this.couponClaimed = res.data.claimed
      } catch (e) { /* ignore */ }
    },
    startCouponTimer() {
      if (this.couponTimer) return
      this.couponTimer = setTimeout(() => {
        if (this.liveStreamActive && !this.couponClaimed) {
          this.showCouponPopup = true
        }
      }, 60000)
    },
    stopCouponTimer() {
      if (this.couponTimer) {
        clearTimeout(this.couponTimer)
        this.couponTimer = null
      }
    },
    async claimCoupon() {
      this.claimLoading = true
      try {
        await api.claimCoupon(this.$route.params.id)
        this.couponClaimed = true
        this.$message.success('优惠券领取成功!')
      } catch (e) {
        this.$message.error(e.response ? e.response.data : '领取失败')
      } finally {
        this.claimLoading = false
      }
    },
    async buyTicket(ticket) {
      try {
        const statusRes = await api.getBlacklistStatus()
        if (statusRes.data.blacklisted) {
          await this.loadCaptcha()
          this.verifyVisible = true
          return
        }
        const res = await api.createOrder({
          ticketTypeId: ticket.id,
          quantity: ticket.buyCount
        })
        this.$message.success('下单成功，请尽快支付')
        this.$router.push(`/payment/${res.data.orderNo}`)
      } catch (e) {
        if (e.response && e.response.status === 403) {
          await this.loadCaptcha()
          this.verifyVisible = true
        } else {
          this.$message.error(e.response ? e.response.data : '下单失败')
        }
      }
    },
    async loadCaptcha() {
      try {
        const res = await api.getCaptcha()
        this.captcha = res.data
        this.captchaAnswer = ''
      } catch (e) {
        this.$message.error('获取验证码失败')
      }
    },
    async submitVerify() {
      if (!this.captchaAnswer) {
        this.$message.warning('请输入答案')
        return
      }
      try {
        await api.verifyCaptcha(this.captcha.captchaId, this.captchaAnswer)
        this.$message.success('验证通过，限制已解除，请重新购票')
        this.verifyVisible = false
      } catch (e) {
        this.$message.error('验证失败，请重试')
        await this.loadCaptcha()
      }
    },
    formatTime(time) {
      if (!time) return ''
      return time.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.event-detail { padding: 20px; max-width: 900px; margin: 0 auto; }
.live-stream-container { position: relative; padding-bottom: 56.25%; height: 0; overflow: hidden; }
.live-stream-container iframe { position: absolute; top: 0; left: 0; width: 100%; height: 100%; }
.coupon-banner { margin-top: 15px; padding: 12px 16px; background: linear-gradient(135deg, #fff9e6, #fff3cd); border-radius: 8px; border: 1px solid #faecd8; }
.coupon-banner-inner { display: flex; align-items: center; }
</style>
