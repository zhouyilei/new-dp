<template>
  <Teleport to="body">
    <div class="toast-stack" role="status" aria-live="polite">
      <TransitionGroup name="toast">
        <div
          v-for="item in toastState.items"
          :key="item.id"
          class="toast-item"
          :class="`toast-${item.type}`"
        >
          <span class="toast-icon">
            <AppIcon v-if="item.type === 'success'" name="check-circle" :size="18" />
            <AppIcon v-else-if="item.type === 'error' || item.type === 'warning'" name="alert" :size="18" />
            <AppIcon v-else name="bolt" :size="16" />
          </span>
          <span class="toast-text">{{ item.message }}</span>
          <button class="toast-close" @click="removeToast(item.id)" aria-label="关闭通知">
            <AppIcon name="x" :size="14" />
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<script setup>
import AppIcon from './AppIcon.vue'
import { toastState, removeToast } from '@/utils/toast'
</script>

<style scoped>
.toast-stack {
  position: fixed;
  top: 22px;
  right: 22px;
  z-index: 9999;
  display: flex;
  flex-direction: column;
  gap: 10px;
  pointer-events: none;
  max-width: min(380px, calc(100vw - 32px));
}

.toast-item {
  pointer-events: auto;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background: var(--bg-surface);
  color: var(--text-primary);
  border: 1px solid var(--border-default);
  box-shadow: var(--shadow-md);
  font-size: 14px;
  font-weight: 500;
}

.toast-icon {
  display: flex;
  flex-shrink: 0;
}

.toast-success {
  border-color: var(--jade-border);
}
.toast-success .toast-icon {
  color: var(--jade);
}

.toast-error {
  border-color: #f3c4c9;
}
.toast-error .toast-icon {
  color: var(--crimson);
}

.toast-warning {
  border-color: var(--amber-border);
}
.toast-warning .toast-icon {
  color: var(--amber);
}

.toast-info .toast-icon {
  color: var(--brand);
}

.toast-text {
  flex: 1;
  line-height: 1.4;
}

.toast-close {
  border: none;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  padding: 2px;
  display: flex;
  border-radius: 6px;
}
.toast-close:hover {
  background: var(--bg-subtle);
  color: var(--text-primary);
}

.toast-enter-active,
.toast-leave-active {
  transition: all 0.24s var(--ease-out);
}
.toast-enter-from {
  opacity: 0;
  transform: translateX(22px) scale(0.96);
}
.toast-leave-to {
  opacity: 0;
  transform: translateX(18px) scale(0.96);
}
</style>
