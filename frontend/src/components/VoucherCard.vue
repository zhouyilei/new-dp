<template>
  <article class="ticket" :class="{ 'is-seckill': isSeckill }">
    <div class="ticket-left">
      <div class="price-stack tabular">
        <span class="currency">¥</span>
        <span class="amount">{{ formatYuan(voucher.payValue) }}</span>
      </div>
      <div class="actual-val tabular">抵扣 ¥{{ formatYuan(voucher.actualValue) }}</div>
      <span v-if="discount" class="discount-tag">{{ discount }}</span>
    </div>

    <div class="ticket-notch" aria-hidden="true">
      <span class="notch top"></span>
      <span class="dash"></span>
      <span class="notch bottom"></span>
    </div>

    <div class="ticket-main">
      <div class="head-row">
        <span v-if="isSeckill" class="badge badge-brand">
          <AppIcon name="bolt" :size="12" />
          限时秒杀
        </span>
        <span v-else class="badge badge-neutral">普通代金券</span>

        <span v-if="shopName" class="shop-tag">{{ shopName }}</span>
      </div>

      <h3 class="ticket-title">{{ voucher.title }}</h3>
      <p v-if="voucher.subTitle" class="ticket-sub">{{ voucher.subTitle }}</p>

      <div v-if="rules.length > 0" class="rule-tags">
        <span v-for="(r, idx) in rules.slice(0, 4)" :key="idx" class="rule-chip">{{ r }}</span>
      </div>

      <div v-if="isSeckill" class="seckill-meta">
        <SeckillCountdown
          :begin-time="voucher.beginTime"
          :end-time="voucher.endTime"
          :stock="voucher.stock"
        />
        <div class="stock-pill tabular">
          <div class="stock-bar">
            <div class="stock-fill" :style="{ width: `${stockPercent}%` }"></div>
          </div>
          <span>余 <strong>{{ voucher.stock ?? 0 }}</strong> 张</span>
        </div>
      </div>
    </div>

    <div class="ticket-action">
      <template v-if="isSeckill">
        <button
          class="btn btn-primary"
          :disabled="disabled"
          @click="$emit('seckill', voucher)"
        >
          <AppIcon name="bolt" :size="14" />
          {{ ctaText }}
        </button>
        <RouterLink
          v-if="showDetailLink"
          :to="{ path: `/seckill/${voucher.id}`, query: { shopId: voucher.shopId } }"
          class="detail-link"
        >
          查看详情 →
        </RouterLink>
      </template>
      <template v-else>
        <button class="btn btn-secondary" @click="$emit('buy-normal', voucher)">
          立即领取
        </button>
      </template>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'
import SeckillCountdown from './SeckillCountdown.vue'
import { formatDiscount, formatYuan, getSeckillStatus, parseRules } from '@/utils/format'

const props = defineProps({
  voucher: { type: Object, required: true },
  shopName: { type: String, default: '' },
  showDetailLink: { type: Boolean, default: true }
})

defineEmits(['seckill', 'buy-normal'])

// Backend convention: type === 1 is seckill voucher, type === 0 is ordinary voucher.
const isSeckill = computed(() => Number(props.voucher.type) === 1)
const rules = computed(() => parseRules(props.voucher.rules))
const discount = computed(() => formatDiscount(props.voucher.payValue, props.voucher.actualValue))
const status = computed(() => getSeckillStatus(props.voucher.beginTime, props.voucher.endTime, props.voucher.stock))
const disabled = computed(() => isSeckill.value && status.value.state !== 'active')
const ctaText = computed(() => {
  if (status.value.state === 'sold_out') return '已售罄'
  if (status.value.state === 'ended') return '已结束'
  if (status.value.state === 'upcoming') return '即将开抢'
  return '立即秒杀'
})
const stockPercent = computed(() => {
  const s = Number(props.voucher.stock || 0)
  return Math.max(4, Math.min(100, s))
})
</script>

<style scoped>
.ticket {
  display: flex;
  align-items: stretch;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-xs);
  overflow: hidden;
  transition: transform 0.22s var(--ease-out), box-shadow 0.22s var(--ease-out), border-color 0.22s ease;
}

.ticket:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
  border-color: var(--border-default);
}

.ticket.is-seckill {
  border-color: var(--brand-border);
  background: linear-gradient(135deg, #fffdfb 0%, #fff7f4 100%);
}

.ticket-left {
  width: 146px;
  flex-shrink: 0;
  padding: 20px 14px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  background: var(--bg-subtle);
}

.ticket.is-seckill .ticket-left {
  background: linear-gradient(160deg, #e75a3d 0%, #cc3d22 100%);
  color: #fff;
}

.price-stack {
  display: flex;
  align-items: baseline;
  line-height: 1;
}

.currency {
  font-size: 16px;
  font-weight: 700;
  margin-right: 2px;
}

.amount {
  font-size: 34px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.actual-val {
  margin-top: 6px;
  font-size: 12px;
  opacity: 0.85;
}

.discount-tag {
  margin-top: 8px;
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  background: rgba(255, 255, 255, 0.22);
  font-size: 11px;
  font-weight: 700;
}

.ticket:not(.is-seckill) .discount-tag {
  background: var(--brand-soft);
  color: var(--brand);
}

.ticket-notch {
  position: relative;
  width: 16px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.notch {
  position: absolute;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: var(--bg-canvas);
  border: 1px solid var(--border-light);
}
.ticket.is-seckill .notch {
  border-color: var(--brand-border);
}
.notch.top {
  top: -9px;
}
.notch.bottom {
  bottom: -9px;
}
.dash {
  width: 1px;
  height: 68%;
  border-left: 1.5px dashed var(--border-default);
}

.ticket-main {
  flex: 1;
  padding: 18px 16px;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.head-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.shop-tag {
  font-size: 12px;
  color: var(--text-muted);
  font-weight: 500;
}

.ticket-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.ticket-sub {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.rule-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 2px;
}

.rule-chip {
  padding: 2px 8px;
  border-radius: var(--radius-xs);
  background: var(--bg-subtle);
  color: var(--text-secondary);
  font-size: 11px;
}

.seckill-meta {
  margin-top: 6px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
}

.stock-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.stock-pill strong {
  color: var(--brand);
}

.stock-bar {
  width: 72px;
  height: 6px;
  border-radius: var(--radius-pill);
  background: #f2ddd6;
  overflow: hidden;
}

.stock-fill {
  height: 100%;
  border-radius: var(--radius-pill);
  background: linear-gradient(90deg, var(--brand) 0%, #f2855c 100%);
}

.ticket-action {
  padding: 18px 20px 18px 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  flex-shrink: 0;
}

.detail-link {
  font-size: 12px;
  color: var(--text-muted);
  transition: color 0.16s ease;
}
.detail-link:hover {
  color: var(--brand);
}

@media (max-width: 720px) {
  .ticket {
    flex-direction: column;
  }
  .ticket-left {
    width: 100%;
    flex-direction: row;
    gap: 12px;
    padding: 14px 16px;
  }
  .actual-val,
  .discount-tag {
    margin-top: 0;
  }
  .ticket-notch {
    display: none;
  }
  .ticket-action {
    padding: 0 16px 16px;
    flex-direction: row;
    justify-content: space-between;
  }
}
</style>
