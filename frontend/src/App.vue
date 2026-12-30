<template>
  <div class="app-shell">
    <AppHeader v-if="!route.meta.bare" />
    <main class="app-main">
      <RouterView v-slot="{ Component }">
        <Transition name="route-fade" mode="out-in">
          <component :is="Component" />
        </Transition>
      </RouterView>
    </main>
    <AppFooter v-if="!route.meta.bare" />
    <ToastHost />
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppHeader from '@/components/AppHeader.vue'
import AppFooter from '@/components/AppFooter.vue'
import ToastHost from '@/components/ToastHost.vue'
import { onUnauthorized } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { toast } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

onMounted(() => {
  onUnauthorized(() => {
    auth.clearSession()
    toast.warning('登录已过期，请重新登录')
    if (route.path !== '/login') {
      router.push({ path: '/login', query: { redirect: route.fullPath } })
    }
  })
  if (auth.isLoggedIn) {
    auth.hydrateUser()
  }
})
</script>

<style scoped>
.app-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.app-main {
  flex: 1;
}
</style>
