<template>
  <div class="countdown-wrap" :class="[`variant-${variant}`, `state-${status.state}`]">
    <template v-if="status.state === 'active' || status.state === 'upcoming'">
      <span class="cd-label">{{ status.state === 'upcoming' ? '距开始' : '距结束' }}</span>
      <div class="cd-blocks tabular">
        <template v-if="parts.days > 0">
          <span class="cd-cell">{{ parts.days }}<small>天</small></span>
        </template>
        <span class="cd-cell">{{ pad(parts.hours) }}</span>
        <span class="cd-sep">:</span>
        <span class="cd-cell">{{ pad(parts.minutes) }}</span>
        <span class="cd-sep">:</span>
        <span class="cd-cell">{{ pad(parts.seconds) }}</span>
      </div>
    </template>
    <span v-else class="cd-static">{{ status.label }}</span>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { getSeckillStatus } from '@/utils/format'

const props = defineProps({
  beginTime: { type: String, default: '' },
  endTime: { type: String, default: '' },
  stock: { type: [Number, String], default: 0 },
  variant: { type: String, default: 'pill' } // 'pill' | 'dark' | 'large'
})

const now = ref(Date.now())
let timer = null

const status = computed(() => getSeckillStatus(props.beginTime, props.endTime, props.stock, now.value))

const parts = computed(() => {
  const diff = Math.max(0, status.value.target - now.value)
  const totalSec = Math.floor(diff / 1000)
  const days = Math.floor(totalSec / 86400)
  const hours = Math.floor((totalSec % 86400) / 3600)
  const minutes = Math.floor((totalSec % 3600) / 60)
  const seconds = totalSec % 60
  return { days, hours, minutes, seconds }
})

const pad = (n) => String(n).padStart(2, '0')

onMounted(() => {
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.countdown-wrap {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  font-weight: 600;
}

.cd-blocks {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.cd-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 22px;
  padding: 0 5px;
  border-radius: 6px;
  background: var(--bg-ink);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.cd-cell small {
  font-size: 10px;
  margin-left: 2px;
  opacity: 0.85;
}

.cd-sep {
  color: var(--text-muted);
  font-weight: 700;
}

.variant-pill .cd-label {
  color: var(--text-secondary);
}

.variant-dark .cd-label {
  color: rgba(255, 255, 255, 0.78);
}
.variant-dark .cd-cell {
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
  backdrop-filter: blur(6px);
}
.variant-dark .cd-sep {
  color: rgba(255, 255, 255, 0.6);
}
.variant-dark .cd-static {
  color: rgba(255, 255, 255, 0.9);
}

.variant-large {
  gap: 12px;
}
.variant-large .cd-label {
  font-size: 14px;
  color: var(--text-secondary);
}
.variant-large .cd-cell {
  min-width: 40px;
  height: 36px;
  font-size: 18px;
  border-radius: 10px;
  background: var(--bg-ink);
}
.variant-large .cd-sep {
  font-size: 18px;
}

.cd-static {
  color: var(--text-muted);
}
</style>
