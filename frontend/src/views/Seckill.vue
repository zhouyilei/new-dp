<template>
  <div class="seckill-page">
    <NavBar />
    <div class="main-content" v-loading="loading">
      <div v-if="voucher">
      <el-card class="seckill-card">
        <div class="seckill-header">
          <h1>{{ voucher.title }}</h1>
          <p class="subtitle">{{ voucher.subTitle }}</p>
        </div>
        <div class="seckill-info">
          <div class="price-section">
            <span class="seckill-price">秒杀价：¥{{ voucher.payValue / 100 }}</span>
            <span class="original-price">原价：¥{{ voucher.actualValue / 100 }}</span>
          </div>
          <div class="stock-section">
            <span class="stock-label">剩余库存：</span>
            <span class="stock-value" :class="{ 'low-stock': stock < 10 }">{{ stock }}</span>
          </div>
          <div class="time-section" v-if="!isStarted">
            <p>距离开始还有：</p>
            <div class="countdown">
              <span class="time-unit">{{ countdown.hours }}时</span>
              <span class="time-unit">{{ countdown.minutes }}分</span>
              <span class="time-unit">{{ countdown.seconds }}秒</span>
            </div>
          </div>
          <div class="time-section" v-else-if="!isEnded">
            <p class="active-label">秒杀进行中</p>
          </div>
          <div class="time-section" v-else>
            <p class="ended-label">秒杀已结束</p>
          </div>
        </div>
        <el-button
          type="danger"
          size="large"
          :disabled="!isStarted || isEnded || stock <= 0 || ordering"
          :loading="ordering"
          @click="handleSeckill"
          class="seckill-btn"
        >
          {{ stock <= 0 ? '已售罄' : (isEnded ? '已结束' : '立即秒杀') }}
        </el-button>
      </el-card>

      <el-card class="rules-card">
        <template #header>
          <h3>秒杀规则</h3>
        </template>
        <ul>
          <li>每位用户限购一件</li>
          <li>秒杀成功后请在30分钟内完成支付</li>
          <li>逾期未支付订单将自动取消</li>
        </ul>
      </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import NavBar from '../components/NavBar.vue'
import { seckillVoucher } from '../api'

const route = useRoute()
const voucher = ref(null)
const stock = ref(0)
const ordering = ref(false)
const loading = ref(true)
const isStarted = ref(false)
const isEnded = ref(false)
const countdown = reactive({ hours: 0, minutes: 0, seconds: 0 })

let timer = null

function fetchVoucher() {
  // 从路由参数获取秒杀券信息
  const query = route.query
  if (query.title) {
    voucher.value = {
      id: route.params.id,
      title: query.title,
      subTitle: query.subTitle,
      payValue: Number(query.payValue),
      actualValue: Number(query.actualValue),
      stock: Number(query.stock),
      beginTime: query.beginTime,
      endTime: query.endTime
    }
    stock.value = Number(query.stock)
    updateStatus()
    startCountdown()
  } else {
    ElMessage.error('秒杀券信息不存在')
  }
  loading.value = false
}

function updateStatus() {
  const now = new Date()
  const beginTime = new Date(voucher.value.beginTime)
  const endTime = new Date(voucher.value.endTime)

  isStarted.value = now >= beginTime
  isEnded.value = now >= endTime
}

function startCountdown() {
  if (timer) clearInterval(timer)

  timer = setInterval(() => {
    const now = new Date()
    const target = isStarted.value ? new Date(voucher.value.endTime) : new Date(voucher.value.beginTime)
    const diff = target - now

    if (diff <= 0) {
      updateStatus()
      if (isEnded.value) {
        clearInterval(timer)
        return
      }
      if (isStarted.value) {
        clearInterval(timer)
        return
      }
    }

    const totalSeconds = Math.max(0, Math.floor(diff / 1000))
    countdown.hours = Math.floor(totalSeconds / 3600)
    countdown.minutes = Math.floor((totalSeconds % 3600) / 60)
    countdown.seconds = totalSeconds % 60
  }, 1000)
}

function handleSeckill() {
  ordering.value = true
  seckillVoucher(route.params.id).then((res) => {
    if (res.success) {
      ElMessage.success('秒杀成功！请尽快完成支付')
      stock.value--
    } else {
      ElMessage.error(res.errorMsg || '秒杀失败')
    }
  }).catch(() => {
    ElMessage.error('秒杀失败，请稍后重试')
  }).finally(() => {
    ordering.value = false
  })
}

onMounted(() => {
  fetchVoucher()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.seckill-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.main-content {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
}

.seckill-card {
  margin-bottom: 20px;
  text-align: center;
}

.seckill-header h1 {
  margin: 0 0 10px 0;
  font-size: 24px;
  color: #303133;
}

.subtitle {
  color: #909399;
  margin-bottom: 20px;
}

.seckill-info {
  margin-bottom: 30px;
}

.price-section {
  margin-bottom: 20px;
}

.seckill-price {
  font-size: 32px;
  color: #f56c6c;
  font-weight: bold;
  margin-right: 20px;
}

.original-price {
  font-size: 16px;
  color: #909399;
  text-decoration: line-through;
}

.stock-section {
  margin-bottom: 20px;
}

.stock-label {
  font-size: 16px;
  color: #606266;
}

.stock-value {
  font-size: 24px;
  font-weight: bold;
  color: #67c23a;
}

.low-stock {
  color: #f56c6c;
}

.time-section {
  margin-bottom: 20px;
}

.time-section p {
  font-size: 16px;
  color: #606266;
  margin-bottom: 10px;
}

.countdown {
  display: flex;
  justify-content: center;
  gap: 10px;
}

.time-unit {
  background: #409eff;
  color: white;
  padding: 10px 20px;
  border-radius: 5px;
  font-size: 20px;
  font-weight: bold;
}

.active-label {
  color: #67c23a;
  font-size: 20px;
  font-weight: bold;
}

.ended-label {
  color: #909399;
  font-size: 20px;
}

.seckill-btn {
  width: 200px;
  height: 50px;
  font-size: 18px;
}

.rules-card h3 {
  margin: 0;
}

.rules-card ul {
  padding-left: 20px;
  color: #606266;
}

.rules-card li {
  margin-bottom: 10px;
}
</style>
