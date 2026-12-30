<template>
  <div class="container detail-page">
    <div class="breadcrumb">
      <button class="btn btn-ghost btn-sm" @click="goBack">
        <AppIcon name="arrow-left" :size="15" />
        返回发现
      </button>
      <span class="sep">/</span>
      <span class="crumb-current">{{ shop?.name || '商铺详情' }}</span>
    </div>

    <div v-if="loading" class="detail-skeleton surface">
      <div class="skeleton sk-main"></div>
      <div class="sk-side">
        <div class="skeleton" style="width: 40%; height: 22px"></div>
        <div class="skeleton" style="width: 82%; height: 34px"></div>
        <div class="skeleton" style="width: 65%; height: 18px"></div>
        <div class="skeleton" style="width: 90%; height: 18px"></div>
        <div class="skeleton" style="width: 100%; height: 84px; margin-top: auto"></div>
      </div>
    </div>

    <div v-else-if="errorText" class="empty-box">
      <AppIcon name="store" :size="40" />
      <h3>{{ errorText }}</h3>
      <p>如果这是新添加的商铺，请先在 Redis 中预热 <code>cache:shop:{{ route.params.id }}</code> 缓存。</p>
      <RouterLink to="/" class="btn btn-primary">返回商铺列表</RouterLink>
    </div>

    <template v-else-if="shop">
      <!-- Shop Hero Card -->
      <section class="shop-hero surface fade-up">
        <div class="gallery-col">
          <div class="main-photo-wrap" @click="lightboxOpen = true">
            <img :src="activeImage" :alt="shop.name" class="main-photo" @error="onMainImgError" />
            <span class="photo-count tabular" v-if="images.length > 0">
              {{ activeIndex + 1 }} / {{ images.length }}
            </span>
          </div>
          <div v-if="images.length > 1" class="thumb-row">
            <button
              v-for="(url, idx) in images"
              :key="idx"
              type="button"
              class="thumb-btn"
              :class="{ active: activeIndex === idx }"
              @click="selectImage(idx)"
            >
              <img :src="url" :alt="`${shop.name}-${idx + 1}`" @error="onThumbError(idx)" />
            </button>
          </div>
        </div>

        <div class="info-col">
          <div class="tag-line">
            <span v-if="categoryName" class="badge badge-jade">{{ categoryName }}</span>
            <span v-if="shop.area" class="badge badge-neutral">{{ shop.area }}</span>
          </div>

          <h1 class="shop-name">{{ shop.name }}</h1>

          <div class="rating-row tabular">
            <div class="stars">
              <AppIcon
                v-for="n in 5"
                :key="n"
                name="star"
                :size="16"
                :class="{ filled: n <= Math.round(Number(shop.score || 0) / 10) }"
              />
            </div>
            <strong class="score-num">{{ formatScore(shop.score) }}</strong>
            <span class="divider">·</span>
            <span>{{ formatCount(shop.comments) }} 条评论</span>
            <span class="divider">·</span>
            <span>已售 {{ formatCount(shop.sold) }}</span>
          </div>

          <div class="meta-list">
            <div class="meta-item">
              <AppIcon name="pin" :size="17" />
              <div>
                <span class="meta-label">门店地址</span>
                <strong>{{ shop.address }}</strong>
              </div>
            </div>
            <div class="meta-item">
              <AppIcon name="clock" :size="17" />
              <div>
                <span class="meta-label">营业时间</span>
                <strong>{{ (shop.openHours || '暂无信息').trim() }}</strong>
              </div>
            </div>
            <div v-if="shop.x && shop.y" class="meta-item tabular">
              <AppIcon name="compass" :size="17" />
              <div>
                <span class="meta-label">地理坐标</span>
                <strong>{{ Number(shop.x).toFixed(4) }}, {{ Number(shop.y).toFixed(4) }}</strong>
              </div>
            </div>
          </div>

          <div class="price-banner tabular">
            <div>
              <span class="pb-label">参考人均消费</span>
              <div class="pb-val">¥{{ shop.avgPrice ?? '--' }}<small>/人</small></div>
            </div>
            <div class="pb-right">
              <span class="badge badge-amber">到店核销可用</span>
            </div>
          </div>
        </div>
      </section>

      <!-- Vouchers Section -->
      <section class="voucher-section fade-up">
        <div class="sec-head">
          <div>
            <h2>店内优惠券</h2>
            <p>秒杀券采用 Redis Lua + Kafka 异步下单，每位用户限购 1 张</p>
          </div>
          <span class="badge badge-neutral tabular">共 {{ vouchers.length }} 张</span>
        </div>

        <div v-if="vouchers.length === 0" class="empty-box">
          <AppIcon name="ticket" :size="34" />
          <h3>这家店暂时还没有上架优惠券</h3>
          <p>可以前往“商家工具”为该商铺发布新的秒杀券或普通代金券。</p>
          <RouterLink :to="{ path: '/console', query: { shopId: shop.id } }" class="btn btn-secondary">
            去发布优惠券
          </RouterLink>
        </div>

        <div v-else class="voucher-stack">
          <template v-if="seckillVouchers.length > 0">
            <div class="group-label">
              <AppIcon name="bolt" :size="14" />
              限时秒杀券
            </div>
            <VoucherCard
              v-for="v in seckillVouchers"
              :key="v.id"
              :voucher="v"
              @seckill="handleSeckillClick"
            />
          </template>

          <template v-if="normalVouchers.length > 0">
            <div class="group-label normal">
              <AppIcon name="ticket" :size="15" />
              普通代金券
            </div>
            <VoucherCard
              v-for="v in normalVouchers"
              :key="v.id"
              :voucher="v"
              @buy-normal="handleNormalBuy"
            />
          </template>
        </div>
      </section>
    </template>

    <!-- Lightbox Modal -->
    <Teleport to="body">
      <div v-if="lightboxOpen" class="lightbox" @click.self="lightboxOpen = false">
        <button class="lb-close" @click="lightboxOpen = false" aria-label="关闭大图">
          <AppIcon name="x" :size="20" />
        </button>
        <img :src="activeImage" :alt="shop?.name" class="lb-img" />
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import VoucherCard from '@/components/VoucherCard.vue'
import { fetchShopDetail } from '@/api/shop'
import { fetchShopVouchers } from '@/api/voucher'
import { useCatalogStore } from '@/stores/catalog'
import { buildFallbackImage, formatCount, formatScore, parseImages } from '@/utils/format'
import { toast } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const catalog = useCatalogStore()

const shop = ref(null)
const vouchers = ref([])
const loading = ref(true)
const errorText = ref('')
const activeIndex = ref(0)
const failedMap = ref({})
const lightboxOpen = ref(false)

const images = computed(() => parseImages(shop.value?.images))
const activeImage = computed(() => {
  const idx = activeIndex.value
  if (images.value.length === 0 || failedMap.value[idx]) {
    return buildFallbackImage(shop.value?.name || '拾味')
  }
  return images.value[idx]
})
const categoryName = computed(() => (shop.value ? catalog.findTypeName(shop.value.typeId) : ''))
const seckillVouchers = computed(() => vouchers.value.filter((v) => Number(v.type) === 1))
const normalVouchers = computed(() => vouchers.value.filter((v) => Number(v.type) !== 1))

async function loadData(id) {
  loading.value = true
  errorText.value = ''
  activeIndex.value = 0
  failedMap.value = {}
  try {
    const [shopRes, voucherRes] = await Promise.all([
      fetchShopDetail(id),
      fetchShopVouchers(id)
    ])
    if (!shopRes?.success || !shopRes.data) {
      shop.value = null
      errorText.value = shopRes?.errorMsg || '商铺不存在'
    } else {
      shop.value = shopRes.data
    }
    vouchers.value = voucherRes?.success && Array.isArray(voucherRes.data) ? voucherRes.data : []
    if (shop.value) {
      vouchers.value.forEach((v) => catalog.cacheVoucher(v, shop.value))
    }
  } finally {
    loading.value = false
  }
}

function selectImage(idx) {
  activeIndex.value = idx
}
function onMainImgError() {
  failedMap.value = { ...failedMap.value, [activeIndex.value]: true }
}
function onThumbError(idx) {
  failedMap.value = { ...failedMap.value, [idx]: true }
}

function handleSeckillClick(voucher) {
  catalog.cacheVoucher(voucher, shop.value)
  router.push({ path: `/seckill/${voucher.id}`, query: { shopId: shop.value.id } })
}

function handleNormalBuy(voucher) {
  toast.info(`「${voucher.title}」普通代金券下单接口暂未开放，请体验限时秒杀券`)
}

function goBack() {
  if (window.history.length > 1) router.back()
  else router.push('/')
}

watch(
  () => route.params.id,
  (id) => {
    if (id) loadData(id)
  }
)

onMounted(async () => {
  await catalog.loadTypes()
  await loadData(route.params.id)
})
</script>

<style scoped>
.detail-page {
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
.sep {
  opacity: 0.5;
}
.crumb-current {
  color: var(--text-primary);
  font-weight: 600;
}

.detail-skeleton {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 28px;
  padding: 24px;
}
.sk-main {
  aspect-ratio: 4 / 3;
  border-radius: var(--radius-md);
}
.sk-side {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.shop-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.18fr) minmax(0, 1fr);
  gap: 30px;
  padding: 22px;
  box-shadow: var(--shadow-sm);
}

.main-photo-wrap {
  position: relative;
  aspect-ratio: 4 / 3;
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--bg-subtle);
  cursor: zoom-in;
}

.main-photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s var(--ease-out);
}
.main-photo-wrap:hover .main-photo {
  transform: scale(1.03);
}

.photo-count {
  position: absolute;
  right: 12px;
  bottom: 12px;
  padding: 4px 10px;
  border-radius: var(--radius-pill);
  background: rgba(28, 25, 23, 0.72);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  backdrop-filter: blur(6px);
}

.thumb-row {
  display: flex;
  gap: 10px;
  margin-top: 12px;
  overflow-x: auto;
}

.thumb-btn {
  padding: 0;
  width: 82px;
  height: 60px;
  flex-shrink: 0;
  border-radius: var(--radius-xs);
  overflow: hidden;
  border: 2px solid transparent;
  cursor: pointer;
  background: var(--bg-subtle);
  opacity: 0.72;
  transition: all 0.16s ease;
}
.thumb-btn.active {
  border-color: var(--brand);
  opacity: 1;
}
.thumb-btn img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info-col {
  display: flex;
  flex-direction: column;
  padding: 4px 0;
}

.tag-line {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.shop-name {
  margin: 0 0 12px;
  font-size: clamp(22px, 2.5vw, 30px);
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.25;
}

.rating-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 13.5px;
  color: var(--text-secondary);
  margin-bottom: 22px;
}

.stars {
  display: inline-flex;
  gap: 2px;
  color: #e4ddd2;
}
.stars .filled {
  color: #e49923;
}
.score-num {
  font-size: 16px;
  color: var(--amber);
}
.divider {
  opacity: 0.45;
}

.meta-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px 0;
  border-top: 1px solid var(--border-light);
  border-bottom: 1px solid var(--border-light);
}

.meta-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  color: var(--text-secondary);
}
.meta-item svg {
  margin-top: 3px;
  color: var(--brand);
  flex-shrink: 0;
}
.meta-item > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.meta-label {
  font-size: 12px;
  color: var(--text-muted);
}
.meta-item strong {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--text-primary);
}

.price-banner {
  margin-top: auto;
  padding-top: 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.pb-label {
  font-size: 12px;
  color: var(--text-muted);
}
.pb-val {
  font-size: 30px;
  font-weight: 800;
  color: var(--brand);
  line-height: 1.1;
}
.pb-val small {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-muted);
  margin-left: 3px;
}

/* Vouchers */
.voucher-section {
  margin-top: 34px;
}

.sec-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}
.sec-head h2 {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
}
.sec-head p {
  margin: 4px 0 0;
  font-size: 13.5px;
  color: var(--text-muted);
}

.voucher-stack {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.group-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: var(--brand);
  margin-top: 6px;
}
.group-label.normal {
  color: var(--text-secondary);
  margin-top: 14px;
}

.lightbox {
  position: fixed;
  inset: 0;
  z-index: 2000;
  background: rgba(15, 13, 12, 0.88);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  backdrop-filter: blur(6px);
}
.lb-img {
  max-width: 92vw;
  max-height: 86vh;
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-lg);
}
.lb-close {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.25);
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

@media (max-width: 900px) {
  .shop-hero,
  .detail-skeleton {
    grid-template-columns: 1fr;
  }
}
</style>
