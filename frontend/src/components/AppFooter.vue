<template>
  <footer class="app-footer">
    <div class="container footer-inner">
      <div class="foot-left">
        <strong>拾味 · 本地生活服务平台</strong>
        <span>Spring Boot 3 · Redis Lua · Kafka 3-Broker KRaft · Vue 3</span>
      </div>
      <div class="foot-links">
        <RouterLink to="/">发现好店</RouterLink>
        <RouterLink to="/seckill">限时秒杀</RouterLink>
        <RouterLink to="/profile">签到中心</RouterLink>
        <RouterLink to="/console">商家工具</RouterLink>
        <a href="http://localhost:8083" target="_blank" rel="noreferrer">
          Kafka-UI
          <AppIcon name="external" :size="12" />
        </a>
      </div>
    </div>
  </footer>
</template>

<script setup>
import AppIcon from './AppIcon.vue'
</script>

<style scoped>
.app-footer {
  margin-top: 64px;
  border-top: 1px solid var(--border-light);
  background: rgba(255, 255, 255, 0.55);
}

.footer-inner {
  padding-top: 28px;
  padding-bottom: 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
}

.foot-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.foot-left strong {
  font-size: 14px;
  color: var(--text-primary);
}

.foot-left span {
  font-size: 12px;
  color: var(--text-muted);
}

.foot-links {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 18px;
  font-size: 13px;
  color: var(--text-secondary);
}

.foot-links a {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  transition: color 0.16s ease;
}

.foot-links a:hover {
  color: var(--brand);
}
</style>
