<template>
  <header class="app-header">
    <div class="container header-inner">
      <RouterLink to="/" class="brand">
        <span class="brand-mark">
          <svg viewBox="0 0 36 36" width="28" height="28">
            <rect width="36" height="36" rx="10" fill="#E04F33" />
            <path d="M11 22c0-5 4-9 9-9 2 0 4 .7 5.5 2-1.5 5-5.5 9-10.5 9-1.5 0-2.8-.7-4-2z" fill="#FFF7F4" />
            <circle cx="14" cy="21" r="2" fill="#E04F33" />
          </svg>
        </span>
        <div class="brand-text">
          <strong>拾味</strong>
          <span>城市生活</span>
        </div>
      </RouterLink>

      <nav class="nav-links">
        <RouterLink to="/" class="nav-item" :class="{ active: route.path === '/' || route.path.startsWith('/shop/') }">
          <AppIcon name="compass" :size="15" />
          发现
        </RouterLink>
        <RouterLink to="/seckill" class="nav-item" :class="{ active: route.path.startsWith('/seckill') }">
          <AppIcon name="bolt" :size="14" />
          秒杀专场
        </RouterLink>
        <RouterLink to="/console" class="nav-item" :class="{ active: route.path === '/console' }">
          <AppIcon name="sliders" :size="14" />
          商家工具
        </RouterLink>
      </nav>

      <form class="search-shell" @submit.prevent="submitSearch">
        <AppIcon name="search" :size="15" class="search-icon" />
        <input
          v-model="keyword"
          type="text"
          class="search-input"
          placeholder="搜索店名、火锅、KTV…"
        />
        <button v-if="keyword" type="button" class="search-clear" @click="clearSearch" aria-label="清空">
          <AppIcon name="x" :size="13" />
        </button>
      </form>

      <div class="header-actions">
        <template v-if="auth.isLoggedIn">
          <RouterLink to="/profile" class="user-pill">
            <span class="avatar">{{ auth.avatarChar }}</span>
            <span class="user-name">{{ auth.displayName }}</span>
            <span v-if="auth.signStreak > 0" class="streak-mini tabular">
              <AppIcon name="flame" :size="12" />{{ auth.signStreak }}
            </span>
          </RouterLink>
        </template>
        <template v-else>
          <RouterLink :to="{ path: '/login', query: route.path !== '/login' ? { redirect: route.fullPath } : {} }" class="btn btn-dark btn-sm">
            登录 / 注册
          </RouterLink>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from './AppIcon.vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const keyword = ref(String(route.query.q || ''))

watch(
  () => route.query.q,
  (val) => {
    keyword.value = String(val || '')
  }
)

function submitSearch() {
  const q = keyword.value.trim()
  router.push({ path: '/', query: q ? { q } : {} })
}

function clearSearch() {
  keyword.value = ''
  if (route.path === '/') {
    router.push({ path: '/' })
  }
}
</script>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 100;
  height: var(--header-height);
  background: rgba(250, 247, 242, 0.86);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border-bottom: 1px solid rgba(221, 213, 201, 0.65);
}

.header-inner {
  height: 100%;
  display: flex;
  align-items: center;
  gap: 20px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
}

.brand-mark {
  display: flex;
  filter: drop-shadow(0 3px 8px rgba(224, 79, 51, 0.25));
}

.brand-text {
  display: flex;
  align-items: baseline;
  gap: 5px;
}

.brand-text strong {
  font-size: 19px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.brand-text span {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-muted);
  letter-spacing: 0.06em;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.nav-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 7px 13px;
  border-radius: var(--radius-pill);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-secondary);
  transition: background 0.16s ease, color 0.16s ease;
}

.nav-item:hover {
  background: var(--bg-subtle);
  color: var(--text-primary);
}

.nav-item.active {
  background: var(--bg-surface);
  color: var(--brand);
  box-shadow: var(--shadow-xs);
  border: 1px solid var(--border-light);
}

.search-shell {
  flex: 1;
  max-width: 340px;
  margin-left: auto;
  height: 38px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 12px;
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  border-radius: var(--radius-pill);
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.search-shell:focus-within {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px rgba(224, 79, 51, 0.1);
}

.search-icon {
  color: var(--text-muted);
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13.5px;
  min-width: 0;
}

.search-clear {
  border: none;
  background: var(--bg-subtle);
  color: var(--text-secondary);
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.header-actions {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.user-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px 4px 4px;
  border-radius: var(--radius-pill);
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.user-pill:hover {
  border-color: var(--border-strong);
  box-shadow: var(--shadow-xs);
}

.avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--brand) 0%, #f17a55 100%);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
}

.user-name {
  font-size: 13.5px;
  font-weight: 600;
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.streak-mini {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px 6px;
  border-radius: var(--radius-pill);
  background: var(--amber-soft);
  color: var(--amber);
  font-size: 11px;
  font-weight: 700;
}

@media (max-width: 900px) {
  .search-shell {
    display: none;
  }
  .header-inner {
    justify-content: space-between;
  }
}

@media (max-width: 640px) {
  .brand-text span,
  .user-name {
    display: none;
  }
  .nav-item {
    padding: 6px 10px;
    font-size: 13px;
  }
  .nav-item svg {
    display: none;
  }
}
</style>
