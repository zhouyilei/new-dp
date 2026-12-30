<template>
  <div class="container hub-page">
    <section class="hub-banner fade-up">
      <div class="hub-copy">
        <span class="badge badge-brand">
          <AppIcon name="bolt" :size="12" />
          限时秒杀专场
        </span>
        <h1>高并发秒杀好券汇聚</h1>
        <p>每次抢购均经过滑动窗口限流与 Redis Lua 原子校验，异步投递至 3 节点 Kafka 集群完成 MySQL 落库。</p>
      </div>
      <div class="arch-flow">
        <div class="flow-step">
          <strong>01</strong>
          <span>AOP 滑动限流</span>
        </div>
        <AppIcon name="arrow-right" :size="16" class="flow-arrow" />
        <div class="flow-step">
          <strong>02</strong>
          <span>Redis Lua 扣库存</span>
        </div>
        <AppIcon name="arrow-right" :size="16" class="flow-arrow" />
        <div class="flow-step">
          <strong>03</strong>
          <span>Kafka 异步下单</span>
        </div>
      </div>
    </section>

    <div class="hub-toolbar">
      <span class="hub-count tabular">
        <template v-if="loading">正在汇总各商铺秒杀券…</template>
        <template v-else>当前共有 <strong>{{ items.length }}</strong> 张秒杀券</template>
      </span>
      <div class="toolbar-actions">
        <button class="btn btn-secondary btn-sm" :disabled="loading" @click="loadAll">
          刷新库存
        </button>
        <RouterLink to="/console" class="btn btn-dark btn-sm">
          <AppIcon name="plus" :size="14" />
          发布新秒杀券
        </RouterLink>
      </div>
    </div>

    <div v-if="loading" class="hub-skeleton">
      <div v-for="n in 3" :key="n" class="skeleton sk-ticket"></div>
    </div>

    <div v-else-if="items.length > 0" class="hub-list">
      <VoucherCard
        v-for="entry in items"
        :key="entry.voucher.id"
        :voucher="entry.voucher"
        :shop-name="entry.shop.name"
        @seckill="goToSeckill(entry)"
      />
    </div>

    <div v-else class="empty-box">
      <AppIcon name="bolt" :size="36" />
      <h3>暂无正在进行或即将开始的秒杀券</h3>
      <p>可以通过“商家工具”一键创建新的秒杀券（后端会自动将库存同步写入 Redis）。</p>
      <RouterLink to="/console" class="btn btn-primary">前往发布秒杀券</RouterLink>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import VoucherCard from '@/components/VoucherCard.vue'
import { searchShopsByName } from '@/api/shop'
import { fetchShopVouchers } from '@/api/voucher'
import { useCatalogStore } from '@/stores/catalog'

const router = useRouter()
const catalog = useCatalogStore()
const items = ref([])
const loading = ref(true)

async function loadAll() {
  loading.value = true
  try {
    const [p1, p2] = await Promise.all([
      searchShopsByName({ name: '', current: 1 }),
      searchShopsByName({ name: '', current: 2 })
    ])
    const shopList = [
      ...(p1?.success && Array.isArray(p1.data) ? p1.data : []),
      ...(p2?.success && Array.isArray(p2.data) ? p2.data : [])
    ]
    const uniqueShops = []
    const seen = new Set()
    for (const s of shopList) {
      if (!seen.has(s.id)) {
        seen.add(s.id)
        uniqueShops.push(s)
      }
    }

    const voucherResults = await Promise.allSettled(
      uniqueShops.map((shop) => fetchShopVouchers(shop.id).then((res) => ({ shop, res })))
    )

    const collected = []
    for (const r of voucherResults) {
      if (r.status === 'fulfilled' && r.value.res?.success && Array.isArray(r.value.res.data)) {
        for (const v of r.value.res.data) {
          if (Number(v.type) === 1) {
            catalog.cacheVoucher(v, r.value.shop)
            collected.push({ voucher: v, shop: r.value.shop })
          }
        }
      }
    }
    items.value = collected
  } finally {
    loading.value = false
  }
}

function goToSeckill(entry) {
  catalog.cacheVoucher(entry.voucher, entry.shop)
  router.push({ path: `/seckill/${entry.voucher.id}`, query: { shopId: entry.shop.id } })
}

onMounted(() => {
  loadAll()
})
</script>

<style scoped>
.hub-page {
  padding-top: 28px;
}

.hub-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 24px;
  padding: 32px;
  border-radius: var(--radius-xl);
  background:
    radial-gradient(420px 220px at 90% 10%, rgba(224, 79, 51, 0.25), transparent 60%),
    linear-gradient(135deg, #211d1b 0%, #171513 100%);
  color: #fff;
  box-shadow: var(--shadow-md);
}

.hub-copy {
  max-width: 520px;
}
.hub-copy h1 {
  margin: 14px 0 8px;
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.02em;
}
.hub-copy p {
  margin: 0;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.72);
  line-height: 1.6;
}

.arch-flow {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.flow-step {
  padding: 12px 14px;
  border-radius: var(--radius-sm);
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 112px;
}
.flow-step strong {
  font-size: 11px;
  color: #ff9c85;
  letter-spacing: 0.08em;
}
.flow-step span {
  font-size: 12.5px;
  font-weight: 600;
}
.flow-arrow {
  color: rgba(255, 255, 255, 0.45);
}

.hub-toolbar {
  margin: 26px 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}
.hub-count {
  font-size: 14px;
  color: var(--text-secondary);
}
.hub-count strong {
  color: var(--brand);
}
.toolbar-actions {
  display: flex;
  gap: 10px;
}

.hub-list,
.hub-skeleton {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.sk-ticket {
  height: 148px;
  border-radius: var(--radius-lg);
}
</style>
