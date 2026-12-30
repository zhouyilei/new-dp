<template>
  <div class="container profile-page fade-up">
    <section class="surface hero-profile">
      <div class="profile-identity">
        <div class="big-avatar">{{ auth.avatarChar }}</div>
        <div>
          <span class="badge badge-jade">已登录会员</span>
          <h1>{{ auth.displayName }}</h1>
          <p class="uid tabular">用户 ID：{{ auth.user?.id ?? '--' }}</p>
        </div>
      </div>

      <button class="btn btn-secondary" @click="handleLogout">
        <AppIcon name="logout" :size="15" />
        退出登录
      </button>
    </section>

    <div class="profile-grid">
      <!-- Daily Check-in Card -->
      <section class="surface checkin-card">
        <div class="cc-head">
          <div>
            <h2>每日签到</h2>
            <p>基于 Redis Bitmap 记录，实时统计当月连续签到天数</p>
          </div>
          <div class="streak-badge tabular">
            <AppIcon name="flame" :size="20" />
            <div>
              <strong>{{ auth.signStreak }}</strong>
              <span>连续签到（天）</span>
            </div>
          </div>
        </div>

        <div class="week-row">
          <div
            v-for="d in 7"
            :key="d"
            class="day-pill tabular"
            :class="{ done: d <= Math.min(auth.signStreak, 7) }"
          >
            <AppIcon v-if="d <= Math.min(auth.signStreak, 7)" name="check" :size="14" />
            <span v-else>{{ d }}</span>
            <small>第{{ d }}天</small>
          </div>
        </div>

        <button
          class="btn btn-jade btn-lg checkin-btn"
          :disabled="signing"
          @click="handleSign"
        >
          <span v-if="signing" class="spinner"></span>
          <AppIcon v-else name="calendar" :size="17" />
          {{ auth.checkedInToday ? '今日已签到（点击刷新连续天数）' : '立即签到' }}
        </button>
      </section>

      <!-- Account Details -->
      <section class="surface info-card">
        <h3>账户资料</h3>
        <div class="kv-list">
          <div class="kv">
            <span>昵称</span>
            <strong>{{ auth.user?.nickName || '--' }}</strong>
          </div>
          <div class="kv">
            <span>所在城市</span>
            <strong>{{ auth.profile?.city || '未填写' }}</strong>
          </div>
          <div class="kv">
            <span>个人简介</span>
            <strong>{{ auth.profile?.introduce || '暂无简介' }}</strong>
          </div>
          <div class="kv tabular">
            <span>积分</span>
            <strong>{{ auth.profile?.credits ?? 0 }}</strong>
          </div>
        </div>

        <div class="quick-actions">
          <RouterLink to="/seckill" class="btn btn-primary btn-sm">去秒杀专场</RouterLink>
          <RouterLink to="/" class="btn btn-secondary btn-sm">浏览好店</RouterLink>
        </div>
      </section>
    </div>

    <!-- My Orders Section -->
    <section class="surface orders-card">
      <div class="orders-head">
        <div>
          <h2>我的订单</h2>
          <p>未支付订单超过 15 分钟将由 Spring Task 自动关闭并回滚库存；支付与关单通过乐观锁保证互斥。</p>
        </div>
        <button class="btn btn-secondary btn-sm" :disabled="loadingOrders" @click="loadOrders">
          刷新订单
        </button>
      </div>

      <div v-if="loadingOrders" class="orders-skeleton">
        <div v-for="n in 2" :key="n" class="skeleton" style="height: 68px; border-radius: 12px"></div>
      </div>

      <div v-else-if="orders.length === 0" class="orders-empty">
        <p>暂无订单记录，去秒杀专场抢一张代金券试试吧。</p>
      </div>

      <div v-else class="orders-list">
        <div v-for="order in orders" :key="order.id" class="order-row">
          <div class="order-meta tabular">
            <div class="order-top">
              <strong>订单 #{{ order.id }}</strong>
              <span class="badge" :class="orderStatusMeta(order.status).cls">
                {{ orderStatusMeta(order.status).label }}
              </span>
            </div>
            <div class="order-sub">
              <span>优惠券 ID：{{ order.voucherId }}</span>
              <span>·</span>
              <span>下单时间：{{ formatDateTime(order.createTime) }}</span>
              <template v-if="order.payTime">
                <span>·</span>
                <span>支付时间：{{ formatDateTime(order.payTime) }}</span>
              </template>
            </div>
          </div>

          <div v-if="Number(order.status) === 1" class="order-actions">
            <button
              class="btn btn-primary btn-sm"
              :disabled="actingId === String(order.id)"
              @click="handlePay(order)"
            >
              立即支付
            </button>
            <button
              class="btn btn-secondary btn-sm"
              :disabled="actingId === String(order.id)"
              @click="handleCancel(order)"
            >
              取消订单
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { cancelVoucherOrder, fetchMyOrders, payVoucherOrder } from '@/api/voucher'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'
import { toast } from '@/utils/toast'

const router = useRouter()
const auth = useAuthStore()
const signing = ref(false)
const orders = ref([])
const loadingOrders = ref(false)
const actingId = ref('')

function orderStatusMeta(status) {
  const s = Number(status)
  if (s === 1) return { label: '未支付', cls: 'badge-amber' }
  if (s === 2) return { label: '已支付', cls: 'badge-jade' }
  if (s === 3) return { label: '已核销', cls: 'badge-neutral' }
  if (s === 4) return { label: '已取消 / 超时关闭', cls: 'badge-neutral' }
  if (s === 5) return { label: '退款中', cls: 'badge-amber' }
  if (s === 6) return { label: '已退款', cls: 'badge-neutral' }
  return { label: `状态 ${status}`, cls: 'badge-neutral' }
}

async function loadOrders() {
  loadingOrders.value = true
  try {
    const res = await fetchMyOrders()
    orders.value = res?.success && Array.isArray(res.data) ? res.data : []
  } finally {
    loadingOrders.value = false
  }
}

async function handlePay(order) {
  actingId.value = String(order.id)
  try {
    const res = await payVoucherOrder(order.id, 1)
    if (res?.success) {
      toast.success('支付成功')
      await loadOrders()
    } else {
      toast.error(res?.errorMsg || '支付失败')
      await loadOrders()
    }
  } finally {
    actingId.value = ''
  }
}

async function handleCancel(order) {
  actingId.value = String(order.id)
  try {
    const res = await cancelVoucherOrder(order.id)
    if (res?.success) {
      toast.success('订单已取消并回滚库存')
      await loadOrders()
    } else {
      toast.error(res?.errorMsg || '取消失败')
      await loadOrders()
    }
  } finally {
    actingId.value = ''
  }
}

async function handleSign() {
  signing.value = true
  try {
    const res = await auth.signIn()
    if (res?.success) {
      toast.success(`签到成功！当前已连续签到 ${auth.signStreak} 天`)
    } else {
      toast.error(res?.errorMsg || '签到失败')
    }
  } finally {
    signing.value = false
  }
}

async function handleLogout() {
  await auth.logout()
  toast.info('已退出登录')
  router.push('/')
}

onMounted(async () => {
  await auth.hydrateUser()
  await loadOrders()
})
</script>

<style scoped>
.profile-page {
  padding-top: 28px;
}

.hero-profile {
  padding: 28px 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 20px;
  margin-bottom: 22px;
  box-shadow: var(--shadow-sm);
}

.profile-identity {
  display: flex;
  align-items: center;
  gap: 20px;
}

.big-avatar {
  width: 72px;
  height: 72px;
  border-radius: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--brand) 0%, #f17a55 100%);
  color: #fff;
  font-size: 30px;
  font-weight: 800;
  box-shadow: var(--shadow-brand);
}

.profile-identity h1 {
  margin: 6px 0 2px;
  font-size: 26px;
  font-weight: 800;
}

.uid {
  margin: 0;
  font-size: 13px;
  color: var(--text-muted);
}

.profile-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(260px, 0.9fr);
  gap: 22px;
  margin-bottom: 22px;
}

.checkin-card,
.info-card,
.orders-card {
  padding: 26px;
}

.cc-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 22px;
}
.cc-head h2,
.orders-head h2 {
  margin: 0 0 4px;
  font-size: 20px;
  font-weight: 800;
}
.cc-head p,
.orders-head p {
  margin: 0;
  font-size: 13px;
  color: var(--text-muted);
}

.streak-badge {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: var(--radius-md);
  background: var(--amber-soft);
  border: 1px solid var(--amber-border);
  color: var(--amber);
}
.streak-badge > div {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}
.streak-badge strong {
  font-size: 22px;
}
.streak-badge span {
  font-size: 11px;
}

.week-row {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 10px;
  margin-bottom: 22px;
}

.day-pill {
  padding: 12px 4px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--border-light);
  background: var(--bg-canvas);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-muted);
}
.day-pill small {
  font-size: 10px;
  font-weight: 500;
}
.day-pill.done {
  background: var(--jade-soft);
  border-color: var(--jade-border);
  color: var(--jade);
}

.checkin-btn {
  width: 100%;
}

.info-card h3 {
  margin: 0 0 16px;
  font-size: 17px;
  font-weight: 700;
}

.kv-list {
  display: flex;
  flex-direction: column;
}
.kv {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--border-light);
  font-size: 14px;
}
.kv span {
  color: var(--text-muted);
}
.kv strong {
  color: var(--text-primary);
  text-align: right;
}

.quick-actions {
  margin-top: 20px;
  display: flex;
  gap: 10px;
}

/* Orders */
.orders-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
}

.orders-skeleton {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.orders-empty {
  padding: 28px;
  text-align: center;
  border-radius: var(--radius-md);
  background: var(--bg-canvas);
  color: var(--text-muted);
  font-size: 14px;
}
.orders-empty p {
  margin: 0;
}

.orders-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.order-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
  padding: 16px 18px;
  border-radius: var(--radius-md);
  background: var(--bg-canvas);
  border: 1px solid var(--border-light);
}

.order-top {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 4px;
  font-size: 14.5px;
}

.order-sub {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 12.5px;
  color: var(--text-muted);
}

.order-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

@media (max-width: 820px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
  .week-row {
    grid-template-columns: repeat(4, 1fr);
  }
}
</style>
