import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getStoredToken, setStoredToken } from '@/api/http'
import {
  checkInToday,
  fetchCurrentUser,
  fetchSignStreak,
  fetchUserInfo,
  loginWithCode,
  logoutAccount
} from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(getStoredToken())
  const user = ref(null)
  const profile = ref(null)
  const signStreak = ref(0)
  const loadingProfile = ref(false)
  const checkedInToday = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))
  const displayName = computed(() => user.value?.nickName || (user.value?.id ? `用户 ${user.value.id}` : '已登录用户'))
  const avatarChar = computed(() => (user.value?.nickName || '拾').slice(0, 1).toUpperCase())

  function clearSession() {
    token.value = ''
    user.value = null
    profile.value = null
    signStreak.value = 0
    checkedInToday.value = false
    setStoredToken('')
  }

  async function login(phone, code) {
    const res = await loginWithCode(phone, code)
    if (!res.success) return res
    token.value = res.data
    setStoredToken(res.data)
    await hydrateUser()
    return res
  }

  async function hydrateUser() {
    if (!token.value) return null
    loadingProfile.value = true
    try {
      const meRes = await fetchCurrentUser()
      if (!meRes?.success || !meRes.data) {
        clearSession()
        return null
      }
      user.value = meRes.data
      const [infoRes, streakRes] = await Promise.allSettled([
        fetchUserInfo(meRes.data.id),
        fetchSignStreak()
      ])
      if (infoRes.status === 'fulfilled' && infoRes.value?.success) {
        profile.value = infoRes.value.data || null
      }
      if (streakRes.status === 'fulfilled' && streakRes.value?.success) {
        signStreak.value = Number(streakRes.value.data || 0)
        if (signStreak.value > 0) checkedInToday.value = true
      }
      return user.value
    } catch {
      clearSession()
      return null
    } finally {
      loadingProfile.value = false
    }
  }

  async function signIn() {
    const res = await checkInToday()
    if (res.success) {
      checkedInToday.value = true
      const streakRes = await fetchSignStreak()
      if (streakRes?.success) {
        signStreak.value = Number(streakRes.data || 0)
      }
    }
    return res
  }

  async function logout() {
    try {
      if (token.value) await logoutAccount()
    } catch {
      // Backend logout is stateless/best-effort
    } finally {
      clearSession()
    }
  }

  return {
    token,
    user,
    profile,
    signStreak,
    checkedInToday,
    loadingProfile,
    isLoggedIn,
    displayName,
    avatarChar,
    clearSession,
    login,
    hydrateUser,
    signIn,
    logout
  }
})
