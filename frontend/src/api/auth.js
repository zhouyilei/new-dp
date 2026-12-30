import http from './http'

export function sendLoginCode(phone) {
  const params = new URLSearchParams({ phone })
  return http.post('/user/code', params)
}

export function loginWithCode(phone, code) {
  return http.post('/user/login', { phone, code })
}

export function logoutAccount() {
  return http.post('/user/logout', null, { silentError: true })
}

export function fetchCurrentUser() {
  return http.get('/user/me', { silentError: true })
}

export function fetchUserInfo(userId) {
  return http.get(`/user/info/${userId}`, { silentError: true })
}

export function checkInToday() {
  return http.post('/user/sign')
}

export function fetchSignStreak() {
  return http.get('/user/sign/count', { silentError: true })
}
