<template>
  <RouterLink :to="`/shop/${shop.id}`" class="shop-card">
    <div class="media-wrap">
      <img
        :src="currentSrc"
        :alt="shop.name"
        loading="lazy"
        class="shop-photo"
        @error="onImgError"
      />
      <div class="media-overlay">
        <span class="score-pill tabular">
          <AppIcon name="star" :size="13" />
          {{ formatScore(shop.score) }}
        </span>
        <span v-if="categoryLabel" class="cat-pill">{{ categoryLabel }}</span>
      </div>
    </div>

    <div class="card-body">
      <div class="eyebrow-row">
        <span v-if="shop.area" class="area-tag">{{ shop.area }}</span>
        <span v-if="shop.openHours" class="hours-text">{{ shop.openHours.trim() }}</span>
      </div>

      <h3 class="shop-title">{{ shop.name }}</h3>

      <p class="shop-addr">
        <AppIcon name="pin" :size="14" />
        <span>{{ shop.address }}</span>
      </p>

      <div class="card-foot">
        <div class="price-group tabular">
          <span class="price-label">人均</span>
          <strong class="price-val">¥{{ shop.avgPrice ?? '--' }}</strong>
        </div>
        <div class="stats-group tabular">
          <span>已售 {{ formatCount(shop.sold) }}</span>
          <span class="dot">·</span>
          <span>{{ formatCount(shop.comments) }} 评</span>
        </div>
      </div>
    </div>
  </RouterLink>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import AppIcon from './AppIcon.vue'
import { buildFallbackImage, formatCount, formatScore, parseImages } from '@/utils/format'

const props = defineProps({
  shop: { type: Object, required: true },
  categoryLabel: { type: String, default: '' }
})

const imageFailed = ref(false)
const imgs = computed(() => parseImages(props.shop.images))
const currentSrc = computed(() => {
  if (imageFailed.value || imgs.value.length === 0) {
    return buildFallbackImage(props.shop.name)
  }
  return imgs.value[0]
})

watch(() => props.shop.id, () => {
  imageFailed.value = false
})

function onImgError() {
  imageFailed.value = true
}
</script>

<style scoped>
.shop-card {
  display: flex;
  flex-direction: column;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-xs);
  transition: transform 0.28s var(--ease-out), box-shadow 0.28s var(--ease-out), border-color 0.22s ease;
}

.shop-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
  border-color: var(--border-default);
}

.media-wrap {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: var(--bg-subtle);
}

.shop-photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s var(--ease-out);
}

.shop-card:hover .shop-photo {
  transform: scale(1.05);
}

.media-overlay {
  position: absolute;
  inset: 12px 12px auto 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.score-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 9px;
  border-radius: var(--radius-pill);
  background: rgba(28, 25, 23, 0.78);
  color: #ffd166;
  font-size: 12px;
  font-weight: 700;
  backdrop-filter: blur(8px);
}

.cat-pill {
  padding: 4px 9px;
  border-radius: var(--radius-pill);
  background: rgba(255, 255, 255, 0.92);
  color: var(--text-primary);
  border: 1px solid rgba(28, 25, 23, 0.1);
  box-shadow: 0 2px 8px rgba(28, 25, 23, 0.08);
  font-size: 11px;
  font-weight: 600;
  backdrop-filter: blur(8px);
}

.card-body {
  flex: 1;
  padding: 15px 16px 16px;
  display: flex;
  flex-direction: column;
}

.eyebrow-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
  font-size: 12px;
}

.area-tag {
  color: var(--brand);
  font-weight: 600;
}

.hours-text {
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.shop-title {
  margin: 0 0 8px;
  font-size: 17px;
  font-weight: 700;
  line-height: 1.35;
  color: var(--text-primary);
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.shop-addr {
  margin: 0 0 14px;
  display: flex;
  align-items: flex-start;
  gap: 5px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.45;
  min-height: 36px;
}

.shop-addr svg {
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--text-muted);
}

.shop-addr span {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-foot {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--border-light);
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.price-group {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.price-label {
  font-size: 12px;
  color: var(--text-muted);
}

.price-val {
  font-size: 18px;
  font-weight: 800;
  color: var(--text-primary);
}

.stats-group {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: var(--text-muted);
}

.dot {
  opacity: 0.5;
}
</style>
