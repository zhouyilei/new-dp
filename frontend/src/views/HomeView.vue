<template>
  <div class="home-page">
    <!-- Asymmetric Editorial Hero -->
    <section class="hero-section">
      <div class="container hero-grid">
        <div class="hero-copy fade-up">
          <div class="hero-kicker">
            <span class="pulse-dot"></span>
            本地生活精选 · 实时同步
          </div>
          <h1 class="hero-title">
            发现城市里的<br />
            <span class="accent-underline">好味道</span>与好去处
          </h1>
          <p class="hero-desc">
            汇集周边餐饮、KTV、休闲与限时秒杀好券，底层由 Redis Lua 原子扣减与 3 节点 Kafka 异步发单保障极速抢购体验。
          </p>

          <form class="hero-search" @submit.prevent="applySearch">
            <AppIcon name="search" :size="18" class="hs-icon" />
            <input
              v-model="localQuery"
              type="text"
              placeholder="输入商铺名称关键字，例如：火锅、茶餐厅、KTV…"
            />
            <button type="submit" class="btn btn-primary">搜索好店</button>
          </form>

          <div class="hot-tags">
            <span class="hot-label">热门搜索</span>
            <button
              v-for="tag in hotKeywords"
              :key="tag"
              type="button"
              class="tag-chip"
              @click="quickSearch(tag)"
            >
              {{ tag }}
            </button>
          </div>
        </div>

        <!-- Spotlight Card -->
        <div class="spotlight-card fade-up" v-if="spotlightVoucher">
          <div class="sp-top">
            <span class="sp-badge">
              <AppIcon name="bolt" :size="13" />
              今日焦点秒杀
            </span>
            <span class="sp-stock tabular">余 <strong>{{ spotlightVoucher.stock ?? 0 }}</strong> 张</span>
          </div>
          <h2 class="sp-title">{{ spotlightVoucher.title }}</h2>
          <p class="sp-sub">{{ spotlightShopName || '精选合作商户' }} · {{ spotlightVoucher.subTitle }}</p>

          <div class="sp-price-row tabular">
            <span class="sp-pay"><small>¥</small>{{ formatYuan(spotlightVoucher.payValue) }}</span>
            <span class="sp-orig">原价 ¥{{ formatYuan(spotlightVoucher.actualValue) }}</span>
            <span v-if="spotlightDiscount" class="sp-fold">{{ spotlightDiscount }}</span>
          </div>

          <div class="sp-foot">
            <SeckillCountdown
              variant="dark"
              :begin-time="spotlightVoucher.beginTime"
              :end-time="spotlightVoucher.endTime"
              :stock="spotlightVoucher.stock"
            />
            <RouterLink
              :to="{ path: `/seckill/${spotlightVoucher.id}`, query: { shopId: spotlightVoucher.shopId } }"
              class="btn btn-primary btn-sm sp-btn"
            >
              立即抢购
              <AppIcon name="arrow-right" :size="14" />
            </RouterLink>
          </div>
        </div>
        <div v-else class="spotlight-card spotlight-fallback fade-up">
          <div class="sp-top">
            <span class="sp-badge">
              <AppIcon name="flame" :size="13" />
              本地生活精选
            </span>
          </div>
          <h2 class="sp-title">限时代金券专场</h2>
          <p class="sp-sub">每日精选高性价比餐饮娱乐券，支持 Redis Lua 秒杀与异步落库。</p>
          <div class="sp-stats-grid tabular">
            <div>
              <strong>{{ catalog.types.length || 10 }}</strong>
              <span>消费品类</span>
            </div>
            <div>
              <strong>{{ shops.length || 14 }}</strong>
              <span>当前展示</span>
            </div>
            <div>
              <strong>3 节点</strong>
              <span>Kafka 集群</span>
            </div>
          </div>
          <RouterLink to="/seckill" class="btn btn-primary btn-sm sp-btn">
            进入秒杀专场
            <AppIcon name="arrow-right" :size="14" />
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- Category Strip -->
    <section class="container category-section">
      <div class="section-head">
        <div>
          <h2 class="section-title">按分类探索</h2>
          <p class="section-sub">点击品类筛选商户，或直接浏览全部好店</p>
        </div>
        <button v-if="activeSearch" class="btn btn-secondary btn-sm" @click="clearSearch">
          清除搜索 “{{ activeSearch }}”
          <AppIcon name="x" :size="13" />
        </button>
      </div>

      <div class="category-strip">
        <button
          type="button"
          class="cat-tile"
          :class="{ active: !activeSearch && activeTypeId === 'all' }"
          @click="selectCategory('all')"
        >
          <span class="cat-icon-box" style="background: #f3eee6; color: #1c1917">
            <AppIcon name="compass" :size="20" />
          </span>
          <span class="cat-name">全部好店</span>
        </button>

        <button
          v-for="item in catalog.types"
          :key="item.id"
          type="button"
          class="cat-tile"
          :class="{ active: !activeSearch && String(activeTypeId) === String(item.id) }"
          @click="selectCategory(item.id)"
        >
          <span
            class="cat-icon-box"
            :style="{
              background: getCategoryMeta(item.name).tint,
              color: getCategoryMeta(item.name).color
            }"
          >
            <AppIcon :name="getCategoryMeta(item.name).icon" :size="20" />
          </span>
          <span class="cat-name">{{ item.name }}</span>
        </button>
      </div>
    </section>

    <!-- Shop Grid -->
    <section class="container list-section">
      <div class="section-head">
        <div>
          <h2 class="section-title">
            <template v-if="activeSearch">“{{ activeSearch }}” 搜索结果</template>
            <template v-else-if="activeTypeId === 'all'">精选商铺</template>
            <template v-else>{{ catalog.findTypeName(activeTypeId) || '精选' }}商户</template>
          </h2>
          <p class="section-sub tabular">
            <template v-if="loading">正在从后端加载商户数据…</template>
            <template v-else>共展示 {{ shops.length }} 家商户</template>
          </p>
        </div>

        <div v-if="!loading && activeTypeId !== 'all' && !activeSearch" class="pager">
          <button class="btn btn-secondary btn-sm" :disabled="currentPage <= 1" @click="changePage(currentPage - 1)">
            <AppIcon name="arrow-left" :size="14" />
            上一页
          </button>
          <span class="page-indicator tabular">第 {{ currentPage }} 页</span>
          <button class="btn btn-secondary btn-sm" :disabled="!hasMore" @click="changePage(currentPage + 1)">
            下一页
            <AppIcon name="arrow-right" :size="14" />
          </button>
        </div>
      </div>

      <div v-if="loading" class="shop-grid">
        <SkeletonCard v-for="n in 8" :key="n" />
      </div>

      <div v-else-if="shops.length > 0" class="shop-grid">
        <ShopCard
          v-for="shop in shops"
          :key="shop.id"
          :shop="shop"
          :category-label="catalog.findTypeName(shop.typeId)"
        />
      </div>

      <div v-else class="empty-box">
        <AppIcon name="store" :size="36" />
        <h3>暂时没有匹配的商铺</h3>
        <p>该分类下目前暂无数据，可以试试切换到“美食”、“KTV”或使用关键字搜索。</p>
        <button class="btn btn-primary" @click="selectCategory('all')">查看全部精选商铺</button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import ShopCard from '@/components/ShopCard.vue'
import SkeletonCard from '@/components/SkeletonCard.vue'
import SeckillCountdown from '@/components/SeckillCountdown.vue'
import { useCatalogStore } from '@/stores/catalog'
import { fetchShopsByType, searchShopsByName } from '@/api/shop'
import { fetchShopVouchers } from '@/api/voucher'
import { formatDiscount, formatYuan, getCategoryMeta } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const catalog = useCatalogStore()

const hotKeywords = ['火锅', '烤肉', 'KTV', '寿司', '茶餐厅']
const localQuery = ref(String(route.query.q || ''))
const activeSearch = ref(String(route.query.q || ''))
const activeTypeId = ref('all')
const currentPage = ref(1)
const hasMore = ref(false)
const shops = ref([])
const loading = ref(true)

const spotlightVoucher = ref(null)
const spotlightShopName = ref('')
const spotlightDiscount = computed(() =>
  spotlightVoucher.value
    ? formatDiscount(spotlightVoucher.value.payValue, spotlightVoucher.value.actualValue)
    : ''
)

async function loadAllFeatured() {
  loading.value = true
  try {
    // Load initial shops using search endpoint (page size 10) across pages for rich home grid
    const [p1, p2] = await Promise.all([
      searchShopsByName({ name: '', current: 1 }),
      searchShopsByName({ name: '', current: 2 })
    ])
    const combined = [
      ...(p1?.success && Array.isArray(p1.data) ? p1.data : []),
      ...(p2?.success && Array.isArray(p2.data) ? p2.data : [])
    ]
    const seen = new Set()
    shops.value = combined.filter((item) => {
      if (seen.has(item.id)) return false
      seen.add(item.id)
      return true
    })
    hasMore.value = false
    await loadSpotlight(shops.value)
  } finally {
    loading.value = false
  }
}

async function loadByCategory(typeId, page = 1) {
  loading.value = true
  try {
    const res = await fetchShopsByType({ typeId, current: page })
    if (res?.success && Array.isArray(res.data)) {
      shops.value = res.data
      // Backend DEFAULT_PAGE_SIZE is 5
      hasMore.value = res.data.length >= 5
    } else {
      shops.value = []
      hasMore.value = false
    }
  } finally {
    loading.value = false
  }
}

async function loadByKeyword(keyword) {
  loading.value = true
  try {
    const res = await searchShopsByName({ name: keyword, current: 1 })
    shops.value = res?.success && Array.isArray(res.data) ? res.data : []
    hasMore.value = false
  } finally {
    loading.value = false
  }
}

async function loadSpotlight(list) {
  if (spotlightVoucher.value || !list?.length) return
  for (const s of list.slice(0, 4)) {
    try {
      const res = await fetchShopVouchers(s.id)
      if (res?.success && Array.isArray(res.data)) {
        const hit = res.data.find((v) => Number(v.type) === 1)
        if (hit) {
          spotlightVoucher.value = hit
          spotlightShopName.value = s.name
          catalog.cacheVoucher(hit, s)
          break
        }
      }
    } catch {
      // Skip non-fatal spotlight lookup failure
    }
  }
}

function selectCategory(id) {
  activeSearch.value = ''
  localQuery.value = ''
  activeTypeId.value = id
  currentPage.value = 1
  if (route.query.q) {
    router.replace({ path: '/' })
  }
  if (id === 'all') {
    loadAllFeatured()
  } else {
    loadByCategory(id, 1)
  }
}

function changePage(page) {
  currentPage.value = page
  loadByCategory(activeTypeId.value, page)
}

function applySearch() {
  const q = localQuery.value.trim()
  router.push({ path: '/', query: q ? { q } : {} })
}

function quickSearch(tag) {
  localQuery.value = tag
  router.push({ path: '/', query: { q: tag } })
}

function clearSearch() {
  selectCategory('all')
}

watch(
  () => route.query.q,
  (q) => {
    const next = String(q || '').trim()
    localQuery.value = next
    activeSearch.value = next
    if (next) {
      loadByKeyword(next)
    } else if (activeTypeId.value === 'all') {
      loadAllFeatured()
    } else {
      loadByCategory(activeTypeId.value, currentPage.value)
    }
  }
)

onMounted(async () => {
  await catalog.loadTypes()
  if (activeSearch.value) {
    await loadByKeyword(activeSearch.value)
    const first = shops.value[0]
    if (first) loadSpotlight([first])
  } else {
    await loadAllFeatured()
  }
})
</script>

<style scoped>
.hero-section {
  position: relative;
  padding: 40px 0 36px;
  background:
    radial-gradient(640px 320px at 86% 18%, rgba(224, 79, 51, 0.12), transparent 62%),
    radial-gradient(560px 300px at 8% 82%, rgba(22, 122, 101, 0.08), transparent 60%);
  border-bottom: 1px solid var(--border-light);
}

.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(300px, 0.9fr);
  gap: 36px;
  align-items: center;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 5px 12px;
  border-radius: var(--radius-pill);
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 18px;
}

.pulse-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--jade);
  box-shadow: 0 0 0 4px rgba(22, 122, 101, 0.16);
}

.hero-title {
  margin: 0 0 14px;
  font-size: clamp(32px, 4.4vw, 48px);
  line-height: 1.15;
  font-weight: 800;
  letter-spacing: -0.03em;
  color: var(--text-primary);
}

.accent-underline {
  color: var(--brand);
  position: relative;
  display: inline-block;
}

.accent-underline::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 4px;
  height: 8px;
  border-radius: 4px;
  background: rgba(224, 79, 51, 0.16);
  z-index: -1;
}

.hero-desc {
  margin: 0 0 24px;
  max-width: 540px;
  font-size: 15.5px;
  color: var(--text-secondary);
  line-height: 1.65;
}

.hero-search {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 6px 6px 16px;
  max-width: 560px;
  background: var(--bg-surface);
  border: 1.5px solid var(--border-default);
  border-radius: var(--radius-pill);
  box-shadow: var(--shadow-sm);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.hero-search:focus-within {
  border-color: var(--brand);
  box-shadow: 0 10px 28px rgba(224, 79, 51, 0.12);
}

.hs-icon {
  color: var(--text-muted);
  flex-shrink: 0;
}

.hero-search input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14.5px;
  min-width: 0;
}

.hot-tags {
  margin-top: 14px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.hot-label {
  font-size: 12px;
  color: var(--text-muted);
  margin-right: 2px;
}

.tag-chip {
  border: 1px solid var(--border-default);
  background: rgba(255, 255, 255, 0.72);
  color: var(--text-secondary);
  padding: 4px 11px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.16s ease;
}

.tag-chip:hover {
  border-color: var(--brand-border);
  background: var(--brand-soft);
  color: var(--brand);
}

/* Spotlight Card */
.spotlight-card {
  position: relative;
  padding: 26px;
  border-radius: var(--radius-xl);
  background:
    radial-gradient(280px 180px at 95% 0%, rgba(224, 79, 51, 0.36), transparent 65%),
    linear-gradient(155deg, #24201d 0%, #161412 100%);
  color: #fff;
  box-shadow: var(--shadow-lg);
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.sp-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 18px;
}

.sp-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 11px;
  border-radius: var(--radius-pill);
  background: rgba(224, 79, 51, 0.22);
  color: #ff9c85;
  border: 1px solid rgba(224, 79, 51, 0.42);
  font-size: 12px;
  font-weight: 700;
}

.sp-stock {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
}
.sp-stock strong {
  color: #ffd166;
}

.sp-title {
  margin: 0 0 8px;
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.sp-sub {
  margin: 0 0 20px;
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.72);
  line-height: 1.5;
}

.sp-price-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 24px;
}

.sp-pay {
  font-size: 40px;
  font-weight: 800;
  line-height: 1;
  color: #ff8e72;
}
.sp-pay small {
  font-size: 20px;
  margin-right: 2px;
}

.sp-orig {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.5);
  text-decoration: line-through;
}

.sp-fold {
  padding: 3px 9px;
  border-radius: var(--radius-pill);
  background: rgba(255, 209, 102, 0.2);
  color: #ffd166;
  font-size: 12px;
  font-weight: 700;
}

.sp-foot {
  padding-top: 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.sp-stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-bottom: 22px;
}
.sp-stats-grid > div {
  padding: 12px 10px;
  border-radius: var(--radius-sm);
  background: rgba(255, 255, 255, 0.06);
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.sp-stats-grid strong {
  font-size: 19px;
  color: #fff;
}
.sp-stats-grid span {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.62);
}

/* Sections */
.category-section {
  padding-top: 34px;
}

.list-section {
  padding-top: 36px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
}

.section-title {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.section-sub {
  margin: 4px 0 0;
  font-size: 13.5px;
  color: var(--text-muted);
}

/* Category strip */
.category-strip {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  gap: 10px;
}

.cat-tile {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 8px;
  border-radius: var(--radius-md);
  background: var(--bg-surface);
  border: 1.5px solid var(--border-light);
  cursor: pointer;
  transition: transform 0.2s var(--ease-out), border-color 0.18s ease, box-shadow 0.18s ease;
}

.cat-tile:hover {
  transform: translateY(-2px);
  border-color: var(--border-strong);
  box-shadow: var(--shadow-xs);
}

.cat-tile.active {
  border-color: var(--brand);
  background: var(--brand-soft);
  box-shadow: 0 6px 16px rgba(224, 79, 51, 0.12);
}

.cat-icon-box {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cat-name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-primary);
  text-align: center;
  white-space: nowrap;
}

/* Shop Grid */
.shop-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.pager {
  display: flex;
  align-items: center;
  gap: 10px;
}

.page-indicator {
  font-size: 13px;
  color: var(--text-secondary);
  font-weight: 600;
}

@media (max-width: 1120px) {
  .shop-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .hero-grid {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  .shop-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .hero-section {
    padding: 26px 0;
  }
  .shop-grid {
    grid-template-columns: 1fr;
  }
  .category-strip {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
  .hero-search .btn {
    padding: 0 14px;
  }
}
</style>
