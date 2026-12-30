<template>
  <div class="container seckill-detail-page">
    <div class="breadcrumb">
      <button class="btn btn-ghost btn-sm" @click="goBack">
        <AppIcon name="arrow-left" :size="15" />
        返回
      </button>
      <span class="sep">/</span>
      <RouterLink to="/seckill" class="crumb-link">秒杀专场</RouterLink>
      <span class="sep">/</span>
      <span class="crumb-current">{{ voucher?.title || '秒杀详情' }}</span>
    </div>

    <div v-if="loading" class="surface sk-box">
      <div class="skeleton" style="height: 280px; border-radius: 16px"></div>
    </div>

    <div v-else-if="!voucher" class="empty-box">
      <AppIcon name="ticket" :size="38" />
      <h3>未找到该秒杀券信息</h3>
      <p>可能是链接参数缺失或优惠券已下架，请从秒杀专场重新进入。</p>
      <RouterLink to="/seckill" class="btn btn-primary">进入秒杀专场</RouterLink>
    </div>

    <div v-else class="checkout-grid fade-up">
      <!-- Left Main Ticket -->
      <div class="surface checkout-card">
        <div class="checkout-head">
          <div class="head-badges">
            <span class="badge badge-brand">
              <AppIcon name="bolt" :size="12" />
              限时秒杀券
            </span>
            <span class="badge" :class="statusBadgeClass">{{ status.label }}</span>
          </div>
          <RouterLink v-if="shop" :to="`/shop/${shop.id}`" class="merchant-link">
            {{ shop.name }}
            <AppIcon name="arrow-right" :size="13" />
          </RouterLink>
        </div>

        <h1 class="ck-title">{{ voucher.title }}</h1>
        <p class="ck-sub">{{ voucher.subTitle || '限量特惠，先到先得' }}</p>

        <div class="price-panel tabular">
          <div class="pay-col">
            <span class="pp-label">秒杀价</span>
            <div class="pp-main">
              <small>¥</small>{{ formatYuan(voucher.payValue) }}
            </div>
          </div>
          <div class="pp-divider"></div>
          <div class="orig-col">
            <span class="pp-label">抵扣价值</span>
            <div class="pp-orig">¥{{ formatYuan(voucher.actualValue) }}</div>
            <span v-if="discount" class="badge badge-amber">{{ discount }}</span>
          </div>
        </div>

        <div class="stock-panel tabular">
          <div class="sp-row">
            <span>剩余库存</span>
            <strong :class="{ low: Number(voucher.stock) < 10 }">{{ voucher.stock ?? 0 }} 张</strong>
          </div>
          <div class="big-bar">
            <div class="big-fill" :style="{ width: `${stockWidth}%` }"></div>
          </div>
          <div class="time-range">
            <span>开始：{{ formatDateTime(voucher.beginTime) || '已生效' }}</span>
            <span>截止：{{ formatDateTime(voucher.endTime) || '长期有效' }}</span>
          </div>
        </div>

        <div class="cd-box">
          <SeckillCountdown
            variant="large"
            :begin-time="voucher.beginTime"
            :end-time="voucher.endTime"
            :stock="voucher.stock"
          />
        </div>

        <!-- Order Success Receipt -->
        <div v-if="orderId" class="receipt-box">
          <div class="receipt-head">
            <AppIcon name="check-circle" :size="20" />
            <strong>抢购成功，订单已异步投递至 Kafka</strong>
          </div>
          <p class="receipt-desc">
            后台消费者 <code>SeckillOrderConsumer</code> 正在创建订单并扣减数据库库存。
          </p>
          <div class="order-id-row tabular">
            <span>订单号：<strong>{{ orderId }}</strong></span>
            <div class="receipt-btns">
              <button type="button" class="btn btn-secondary btn-sm" @click="copyOrderId">
                <AppIcon name="copy" :size="13" />
                复制单号
              </button>
              <RouterLink to="/profile" class="btn btn-jade btn-sm">
                去支付 / 查看订单
              </RouterLink>
            </div>
          </div>
        </div>

        <button
          class="btn btn-primary btn-lg grab-btn"
          :disabled="submitting || status.state !== 'active' || Boolean(orderId)"
          @click="handleGrab"
        >
          <span v-if="submitting" class="spinner"></span>
          <AppIcon v-else name="bolt" :size="18" />
          {{ grabButtonText }}
        </button>

        <p v-if="!auth.isLoggedIn" class="login-tip">
          需要登录后才能参与秒杀，点击按钮将自动跳转登录页并在完成后返回此处。
        </p>
      </div>

      <!-- Right Rules & Architecture Panel -->
      <aside class="side-stack">
        <div class="surface side-card">
          <h3>使用规则</h3>
          <ul v-if="rules.length > 0" class="rule-list">
            <li v-for="(line, i) in rules" :key="i">
              <AppIcon name="check" :size="15" />
              <span>{{ line }}</span>
            </li>
          </ul>
          <p v-else class="muted-text">以门店实际规则为准，每位用户限购 1 张。</p>
        </div>

        <div class="surface side-card">
          <h3>秒杀保障机制</h3>
          <div class="guarantee-list">
            <div>
              <AppIcon name="shield" :size="16" />
              <div>
                <strong>一人一单防重复</strong>
                <span>Redis Set + Redisson 分布式锁双重校验</span>
              </div>
            </div>
            <div>
              <AppIcon name="bolt" :size="16" />
              <div>
                <strong>滑动窗口限流保护</strong>
                <span>单接口 10 秒内最多 5 次请求（全局共享）</span>
              </div>
            </div>
            <div>
              <AppIcon name="check-circle" :size="16" />
              <div>
                <strong>定时对账自动补发</strong>
                <span>每分钟比对 Redis 订单与 MySQL，防止消息丢失</span>
              </div>
            </div>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import SeckillCountdown from '@/components/SeckillCountdown.vue'
import { fetchShopDetail } from '@/api/shop'
import { fetchShopVouchers, submitSeckillOrder } from '@/api/voucher'
import { useAuthStore } from '@/stores/auth'
import { useCatalogStore } from '@/stores/catalog'
import {
  formatDateTime,
  formatDiscount,
  formatYuan,
  getSeckillStatus,
  parseRules
} from '@/utils/format'
import { toast } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const catalog = useCatalogStore()

const loading = ref(true)
const voucher = ref(null)
const shop = ref(null)
const submitting = ref(false)
const orderId = ref('')

const status = computed(() =>
  getSeckillStatus(voucher.value?.beginTime, voucher.value?.endTime, voucher.value?.stock)
)
const statusBadgeClass = computed(() => {
  if (status.value.state === 'active') return 'badge-jade'
  if (status.value.state === 'upcoming') return 'badge-amber'
  return 'badge-neutral'
})
const discount = computed(() =>
  voucher.value ? formatDiscount(voucher.value.payValue, voucher.value.actualValue) : ''
)
const rules = computed(() => parseRules(voucher.value?.rules))
const stockWidth = computed(() => {
  const s = Number(voucher.value?.stock || 0)
  return Math.max(0, Math.min(100, s))
})
const grabButtonText = computed(() => {
  if (orderId.value) return '已抢购成功'
  if (submitting.value) return '正在抢购…'
  if (status.value.state === 'sold_out') return '已售罄'
  if (status.value.state === 'ended') return '秒杀已结束'
  if (status.value.state === 'upcoming') return '即将开抢'
  return '立即抢购'
})

async function hydrate() {
  loading.value = true
  const voucherId = String(route.params.id)
  const queryShopId = route.query.shopId
  try {
    if (queryShopId) {
      const [sRes, vRes] = await Promise.all([
        fetchShopDetail(queryShopId),
        fetchShopVouchers(queryShopId)
      ])
      if (sRes?.success) shop.value = sRes.data
      if (vRes?.success && Array.isArray(vRes.data)) {
        const match = vRes.data.find((v) => String(v.id) === voucherId)
        if (match) {
          voucher.value = { ...match }
          catalog.cacheVoucher(match, shop.value)
        }
      }
    }
    if (!voucher.value) {
      const cached = catalog.getCachedVoucher(voucherId)
      if (cached) {
        voucher.value = { ...cached.voucher }
        shop.value = cached.shop
      }
    }
  } finally {
    loading.value = false
  }
}

async function handleGrab() {
  if (!auth.isLoggedIn) {
    toast.warning('请先登录后参与秒杀')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  submitting.value = true
  try {
    const res = await submitSeckillOrder(voucher.value.id)
    if (res?.success) {
      orderId.value = String(res.data ?? '')
      if (Number(voucher.value.stock) > 0) {
        voucher.value.stock = Number(voucher.value.stock) - 1
      }
      toast.success('秒杀成功！订单已发送至异步队列')
    } else {
      toast.error(res?.errorMsg || '秒杀失败，请稍后重试')
    }
  } catch {
    // Error toast handled in axios interceptor
  } finally {
    submitting.value = false
  }
}

async function copyOrderId() {
  try {
    await navigator.clipboard.writeText(orderId.value)
    toast.success('订单号已复制')
  } catch {
    toast.info(`订单号：${orderId.value}`)
  }
}

function goBack() {
  if (window.history.length > 1) router.back()
  else router.push('/seckill')
}

onMounted(hydrate)
</script>

<style scoped>
.seckill-detail-page {
  padding-top: 22px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 18px;
  font-size: 13.5px;
  color: var(--text-muted);
}
.crumb-link:hover {
  color: var(--brand);
}
.crumb-current {
  color: var(--text-primary);
  font-weight: 600;
}

.sk-box {
  padding: 28px;
}

.checkout-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(280px, 0.85fr);
  gap: 24px;
  align-items: start;
}

.checkout-card {
  padding: 30px;
  box-shadow: var(--shadow-sm);
}

.checkout-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.head-badges {
  display: flex;
  gap: 8px;
}
.merchant-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}
.merchant-link:hover {
  color: var(--brand);
}

.ck-title {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.02em;
}
.ck-sub {
  margin: 0 0 24px;
  font-size: 15px;
  color: var(--text-secondary);
}

.price-panel {
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 22px;
  border-radius: var(--radius-md);
  background: linear-gradient(135deg, #fff5f1 0%, #fdfaf5 100%);
  border: 1px solid var(--brand-border);
  margin-bottom: 22px;
}
.pp-label {
  display: block;
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 4px;
}
.pp-main {
  font-size: 46px;
  font-weight: 800;
  line-height: 1;
  color: var(--brand);
}
.pp-main small {
  font-size: 22px;
  margin-right: 3px;
}
.pp-divider {
  width: 1px;
  height: 52px;
  background: var(--brand-border);
}
.pp-orig {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-secondary);
  text-decoration: line-through;
  margin-bottom: 6px;
}

.stock-panel {
  margin-bottom: 22px;
}
.sp-row {
  display: flex;
  justify-content: space-between;
  font-size: 13.5px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.sp-row strong {
  color: var(--jade);
}
.sp-row strong.low {
  color: var(--brand);
}
.big-bar {
  height: 10px;
  border-radius: var(--radius-pill);
  background: var(--bg-subtle);
  overflow: hidden;
}
.big-fill {
  height: 100%;
  border-radius: var(--radius-pill);
  background: linear-gradient(90deg, var(--brand) 0%, #f48b63 100%);
  transition: width 0.3s ease;
}
.time-range {
  margin-top: 8px;
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: var(--text-muted);
}

.cd-box {
  padding: 16px;
  border-radius: var(--radius-md);
  background: var(--bg-subtle);
  display: flex;
  justify-content: center;
  margin-bottom: 22px;
}

.receipt-box {
  padding: 18px;
  border-radius: var(--radius-md);
  background: var(--jade-soft);
  border: 1px solid var(--jade-border);
  margin-bottom: 20px;
}
.receipt-head {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--jade);
  font-size: 15px;
}
.receipt-desc {
  margin: 8px 0 12px;
  font-size: 13px;
  color: var(--text-secondary);
}
.receipt-desc code {
  padding: 1px 5px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.7);
  font-family: var(--font-mono);
  font-size: 12px;
}
.order-id-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 13.5px;
}
.receipt-btns {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.grab-btn {
  width: 100%;
}

.login-tip {
  margin: 12px 0 0;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-muted);
}

.side-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.side-card {
  padding: 22px;
}
.side-card h3 {
  margin: 0 0 14px;
  font-size: 16px;
  font-weight: 700;
}

.rule-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.rule-list li {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 13.5px;
  color: var(--text-secondary);
}
.rule-list svg {
  color: var(--jade);
  margin-top: 3px;
  flex-shrink: 0;
}

.guarantee-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.guarantee-list > div {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  color: var(--brand);
}
.guarantee-list > div > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.guarantee-list strong {
  font-size: 13.5px;
  color: var(--text-primary);
}
.guarantee-list span {
  font-size: 12px;
  color: var(--text-muted);
}

.muted-text {
  margin: 0;
  font-size: 13.5px;
  color: var(--text-muted);
}

@media (max-width: 900px) {
  .checkout-grid {
    grid-template-columns: 1fr;
  }
}
</style>
