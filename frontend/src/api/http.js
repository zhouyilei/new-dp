import axios from 'axios'
import { toast } from '@/utils/toast'

const TOKEN_KEY = 'newdp_token'

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
}

let unauthorizedHandler = null
export function onUnauthorized(handler) {
  unauthorizedHandler = handler
}

const http = axios.create({
  baseURL: '/api',
  timeout: 12000
})

http.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = token
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      setStoredToken('')
      if (unauthorizedHandler) {
        unauthorizedHandler()
      } else {
        toast.warning('请先登录后再操作')
      }
      return Promise.reject(Object.assign(error, { isAuthError: true }))
    }
    if (status === 429) {
      const rateMsg = error.response?.data?.errorMsg || '请求过于频繁，请稍后再试'
      if (!error.config?.silentError) {
        toast.warning(rateMsg)
      }
      return Promise.reject(Object.assign(error, { isRateLimited: true }))
    }
    const msg = error.code === 'ECONNABORTED'
      ? '请求超时，请检查后端服务是否已启动'
      : '网络异常，请确认后端服务（8081）正在运行'
    if (!error.config?.silentError) {
      toast.error(msg)
    }
    return Promise.reject(error)
  }
)

export default http
