<template>
  <div class="container console-page fade-up">
    <div class="console-head">
      <div>
        <span class="badge badge-neutral">联调与运营面板</span>
        <h1>商家工具</h1>
        <p>直接调用后端 <code>POST /voucher/seckill</code> 与 <code>POST /shop</code> 接口，方便演示与联调。</p>
      </div>
      <div class="tabs">
        <button
          type="button"
          class="tab-btn"
          :class="{ active: tab === 'seckill' }"
          @click="tab = 'seckill'"
        >
          <AppIcon name="bolt" :size="14" />
          发布秒杀券
        </button>
        <button
          type="button"
          class="tab-btn"
          :class="{ active: tab === 'shop' }"
          @click="tab = 'shop'"
        >
          <AppIcon name="store" :size="15" />
          新增商铺
        </button>
      </div>
    </div>

    <!-- Publish Seckill Voucher -->
    <section v-if="tab === 'seckill'" class="surface form-card">
      <div class="fc-head">
        <h2>新增秒杀券（自动同步 Redis 库存）</h2>
        <p>后端保存至 MySQL 的同时会自动写入 <code>seckill:stock:&lt;voucherId&gt;</code>。</p>
      </div>

      <form class="grid-form" @submit.prevent="submitVoucher">
        <div class="field">
          <label class="field-label">所属商铺</label>
          <select v-model="vForm.shopId" class="select">
            <option v-for="s in shopOptions" :key="s.id" :value="s.id">
              #{{ s.id }} · {{ s.name }}
            </option>
          </select>
        </div>

        <div class="field">
          <label class="field-label">代金券标题</label>
          <input v-model="vForm.title" type="text" class="input" placeholder="如：88元双人套餐秒杀券" required />
        </div>

        <div class="field full">
          <label class="field-label">副标题</label>
          <input v-model="vForm.subTitle" type="text" class="input" placeholder="如：周一至周日通用，免预约" />
        </div>

        <div class="field-row-3 full">
          <div class="field">
            <label class="field-label">秒杀价（元）</label>
            <input v-model.number="vForm.payYuan" type="number" step="0.01" min="0.01" class="input tabular" required />
          </div>

          <div class="field">
            <label class="field-label">抵扣面额（元）</label>
            <input v-model.number="vForm.actualYuan" type="number" step="0.01" min="0.01" class="input tabular" required />
          </div>

          <div class="field">
            <label class="field-label">秒杀库存（张）</label>
            <input v-model.number="vForm.stock" type="number" min="1" class="input tabular" required />
          </div>
        </div>

        <div class="field">
          <label class="field-label">生效开始时间</label>
          <input v-model="vForm.beginTime" type="datetime-local" class="input tabular" required />
        </div>

        <div class="field">
          <label class="field-label">生效结束时间</label>
          <input v-model="vForm.endTime" type="datetime-local" class="input tabular" required />
        </div>

        <div class="field full">
          <label class="field-label">使用规则（每行一条）</label>
          <textarea v-model="vForm.rules" class="textarea" placeholder="全场通用&#10;无需预约&#10;仅限堂食"></textarea>
        </div>

        <div class="form-actions full">
          <button type="submit" class="btn btn-primary btn-lg" :disabled="savingVoucher">
            <span v-if="savingVoucher" class="spinner"></span>
            <AppIcon v-else name="bolt" :size="16" />
            立即发布并同步库存
          </button>
          <RouterLink v-if="createdVoucherId" :to="{ path: `/seckill/${createdVoucherId}`, query: { shopId: vForm.shopId } }" class="btn btn-jade">
            查看刚发布的秒杀券 →
          </RouterLink>
        </div>
      </form>
    </section>

    <!-- Create Shop -->
    <section v-else class="surface form-card">
      <div class="fc-head">
        <h2>新增商铺</h2>
        <p>写入 MySQL <code>tb_shop</code>；因详情接口启用了逻辑过期缓存，新增后需在 Redis 预热对应 <code>cache:shop:&lt;id&gt;</code>。</p>
      </div>

      <form class="grid-form" @submit.prevent="submitShop">
        <div class="field">
          <label class="field-label">商铺名称</label>
          <input v-model="sForm.name" type="text" class="input" placeholder="如：拾味小馆(运河店)" required />
        </div>

        <div class="field">
          <label class="field-label">商铺分类</label>
          <select v-model="sForm.typeId" class="select">
            <option v-for="t in catalog.types" :key="t.id" :value="t.id">{{ t.name }}</option>
          </select>
        </div>

        <div class="field">
          <label class="field-label">所在商圈</label>
          <input v-model="sForm.area" type="text" class="input" placeholder="如：运河上街" />
        </div>

        <div class="field">
          <label class="field-label">详细地址</label>
          <input v-model="sForm.address" type="text" class="input" placeholder="街道门牌号" required />
        </div>

        <div class="field">
          <label class="field-label">人均价格（元）</label>
          <input v-model.number="sForm.avgPrice" type="number" min="1" class="input tabular" required />
        </div>

        <div class="field">
          <label class="field-label">营业时间</label>
          <input v-model="sForm.openHours" type="text" class="input" placeholder="10:00-22:00" />
        </div>

        <div class="field full">
          <label class="field-label">图片地址（多个用英文逗号隔开，留空将展示默认封面）</label>
          <input v-model="sForm.images" type="text" class="input" placeholder="https://example.com/photo.jpg" />
        </div>

        <div class="form-actions full">
          <button type="submit" class="btn btn-dark btn-lg" :disabled="savingShop">
            <span v-if="savingShop" class="spinner"></span>
            <AppIcon v-else name="plus" :size="16" />
            提交新增商铺
          </button>
          <span v-if="createdShopId" class="badge badge-jade tabular">已创建商铺 ID：{{ createdShopId }}</span>
        </div>
      </form>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { createShop, searchShopsByName } from '@/api/shop'
import { createSeckillVoucher } from '@/api/voucher'
import { useCatalogStore } from '@/stores/catalog'
import { toast } from '@/utils/toast'

const route = useRoute()
const catalog = useCatalogStore()
const tab = ref('seckill')
const shopOptions = ref([])

const now = new Date()
const pad = (n) => String(n).padStart(2, '0')
const toLocalInput = (d) =>
  `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`

const nextWeek = new Date(now.getTime() + 7 * 86400 * 1000)

const vForm = reactive({
  shopId: Number(route.query.shopId || 1),
  title: '限时特惠 50 元代金券',
  subTitle: '全场通用，到店核销',
  payYuan: 29.9,
  actualYuan: 50,
  stock: 50,
  beginTime: toLocalInput(new Date(now.getTime() - 60000)),
  endTime: toLocalInput(nextWeek),
  rules: '全场通用\n无需预约\n每位用户限购一张'
})

const sForm = reactive({
  name: '',
  typeId: 1,
  area: '',
  address: '',
  avgPrice: 68,
  openHours: '10:00-22:00',
  images: ''
})

const savingVoucher = ref(false)
const createdVoucherId = ref(null)
const savingShop = ref(false)
const createdShopId = ref(null)

async function submitVoucher() {
  savingVoucher.value = true
  createdVoucherId.value = null
  try {
    const payload = {
      shopId: Number(vForm.shopId),
      title: vForm.title.trim(),
      subTitle: vForm.subTitle.trim(),
      rules: vForm.rules.trim(),
      payValue: Math.round(Number(vForm.payYuan) * 100),
      actualValue: Math.round(Number(vForm.actualYuan) * 100),
      type: 1,
      status: 1,
      stock: Number(vForm.stock),
      beginTime: vForm.beginTime.length === 16 ? `${vForm.beginTime}:00` : vForm.beginTime,
      endTime: vForm.endTime.length === 16 ? `${vForm.endTime}:00` : vForm.endTime
    }
    const res = await createSeckillVoucher(payload)
    if (res?.success) {
      createdVoucherId.value = res.data
      toast.success(`秒杀券已发布（ID: ${res.data}），库存已同步到 Redis`)
    } else {
      toast.error(res?.errorMsg || '发布失败')
    }
  } finally {
    savingVoucher.value = false
  }
}

async function submitShop() {
  savingShop.value = true
  createdShopId.value = null
  try {
    const payload = {
      name: sForm.name.trim(),
      typeId: Number(sForm.typeId),
      area: sForm.area.trim(),
      address: sForm.address.trim(),
      avgPrice: Number(sForm.avgPrice),
      openHours: sForm.openHours.trim(),
      images: sForm.images.trim(),
      x: 120.15,
      y: 30.32,
      sold: 0,
      comments: 0,
      score: 48
    }
    const res = await createShop(payload)
    if (res?.success) {
      createdShopId.value = res.data
      toast.success(`商铺已创建（ID: ${res.data}）`)
      shopOptions.value.push({ id: res.data, name: payload.name })
    } else {
      toast.error(res?.errorMsg || '创建商铺失败')
    }
  } finally {
    savingShop.value = false
  }
}

onMounted(async () => {
  await catalog.loadTypes()
  if (catalog.types.length > 0) sForm.typeId = catalog.types[0].id
  const [p1, p2] = await Promise.all([
    searchShopsByName({ name: '', current: 1 }),
    searchShopsByName({ name: '', current: 2 })
  ])
  const all = [
    ...(p1?.success && Array.isArray(p1.data) ? p1.data : []),
    ...(p2?.success && Array.isArray(p2.data) ? p2.data : [])
  ]
  const seen = new Set()
  shopOptions.value = all.filter((s) => {
    if (seen.has(s.id)) return false
    seen.add(s.id)
    return true
  })
  if (!route.query.shopId && shopOptions.value.length > 0) {
    vForm.shopId = shopOptions.value[0].id
  }
})
</script>

<style scoped>
.console-page {
  padding-top: 28px;
}

.console-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 22px;
}
.console-head h1 {
  margin: 8px 0 4px;
  font-size: 28px;
  font-weight: 800;
}
.console-head p {
  margin: 0;
  font-size: 14px;
  color: var(--text-muted);
}
.console-head code,
.fc-head code {
  padding: 2px 6px;
  border-radius: 5px;
  background: var(--bg-subtle);
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--brand);
}

.tabs {
  display: inline-flex;
  padding: 4px;
  border-radius: var(--radius-pill);
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
}
.tab-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.16s ease;
}
.tab-btn.active {
  background: var(--bg-surface);
  color: var(--brand);
  box-shadow: var(--shadow-xs);
}

.form-card {
  padding: 28px;
  box-shadow: var(--shadow-xs);
}
.fc-head h2 {
  margin: 0 0 4px;
  font-size: 19px;
  font-weight: 700;
}
.fc-head p {
  margin: 0 0 22px;
  font-size: 13px;
  color: var(--text-muted);
}

.grid-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}
.field.full,
.field-row-3.full,
.form-actions.full {
  grid-column: 1 / -1;
}
.field-row-3 {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.form-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  padding-top: 8px;
}

@media (max-width: 720px) {
  .grid-form,
  .field-row-3 {
    grid-template-columns: 1fr;
  }
}
</style>
