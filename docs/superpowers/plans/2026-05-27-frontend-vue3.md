# Frontend Vue 3 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a Vue 3 + Vite + Element Plus frontend for the HmdpDianping backend, supporting login, shop listing, shop detail, and seckill voucher features.

**Architecture:** Single-page application with Vue Router for navigation, Pinia for state management (user token), and Axios for API requests. Vite dev server proxies `/api` to backend at `localhost:8081`.

**Tech Stack:** Vue 3, Vite, Element Plus, Vue Router, Pinia, Axios

---

## File Structure

```
frontend/
├── src/
│   ├── views/
│   │   ├── Login.vue          # Login page
│   │   ├── ShopList.vue       # Shop listing page
│   │   ├── ShopDetail.vue     # Shop detail page
│   │   └── Seckill.vue        # Seckill voucher page
│   ├── components/
│   │   └── NavBar.vue         # Navigation bar component
│   ├── router/
│   │   └── index.js           # Vue Router configuration
│   ├── stores/
│   │   └── user.js            # Pinia user store (token management)
│   ├── api/
│   │   ├── request.js         # Axios instance with interceptors
│   │   └── index.js           # API functions
│   ├── App.vue                # Root component
│   └── main.js                # Entry point
├── public/
│   └── favicon.ico
├── index.html
├── vite.config.js
└── package.json
```

---

### Task 1: Initialize Vue 3 + Vite Project

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.js`
- Create: `frontend/index.html`
- Create: `frontend/src/main.js`
- Create: `frontend/src/App.vue`

- [ ] **Step 1: Create package.json**

```json
{
  "name": "hmdp-frontend",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "vue": "^3.4.0",
    "vue-router": "^4.2.5",
    "pinia": "^2.1.7",
    "axios": "^1.6.2",
    "element-plus": "^2.4.4"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^4.5.2",
    "vite": "^5.0.10"
  }
}
```

- [ ] **Step 2: Create vite.config.js**

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      }
    }
  }
})
```

- [ ] **Step 3: Create index.html**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>黑马点评</title>
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.js"></script>
</body>
</html>
```

- [ ] **Step 4: Create src/main.js**

```javascript
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus)
app.mount('#app')
```

- [ ] **Step 5: Create src/App.vue**

```vue
<template>
  <router-view />
</template>

<script setup>
</script>

<style>
body {
  margin: 0;
  padding: 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}
</style>
```

- [ ] **Step 6: Install dependencies**

Run: `cd frontend && npm install`
Expected: Dependencies installed successfully

- [ ] **Step 7: Commit**

```bash
git add frontend/
git commit -m "feat: initialize Vue 3 + Vite project"
```

---

### Task 2: Create Router and Store

**Files:**
- Create: `frontend/src/router/index.js`
- Create: `frontend/src/stores/user.js`

- [ ] **Step 1: Create router/index.js**

```javascript
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/',
    name: 'ShopList',
    component: () => import('../views/ShopList.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/shop/:id',
    name: 'ShopDetail',
    component: () => import('../views/ShopDetail.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/seckill/:id',
    name: 'Seckill',
    component: () => import('../views/Seckill.vue'),
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router
```

- [ ] **Step 2: Create stores/user.js**

```javascript
import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')

  function setToken(newToken) {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }

  function clearToken() {
    token.value = ''
    localStorage.removeItem('token')
  }

  return { token, setToken, clearToken }
})
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/router/ frontend/src/stores/
git commit -m "feat: add Vue Router and Pinia user store"
```

---

### Task 3: Create API Layer

**Files:**
- Create: `frontend/src/api/request.js`
- Create: `frontend/src/api/index.js`

- [ ] **Step 1: Create api/request.js**

```javascript
import axios from 'axios'
import { useUserStore } from '../stores/user'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers['authorization'] = userStore.token
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

request.interceptors.response.use(
  (response) => {
    return response.data
  },
  (error) => {
    if (error.response?.status === 401) {
      const userStore = useUserStore()
      userStore.clearToken()
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

export default request
```

- [ ] **Step 2: Create api/index.js**

```javascript
import request from './request'

// User APIs
export function sendCode(phone) {
  return request.post('/user/code', { phone })
}

export function login(data) {
  return request.post('/user/login', data)
}

export function getUserInfo() {
  return request.get('/user/me')
}

// Shop APIs
export function getShopList(params) {
  return request.get('/shop/list', { params })
}

export function getShopById(id) {
  return request.get(`/shop/${id}`)
}

// Shop Type APIs
export function getShopTypeList() {
  return request.get('/shop-type/list')
}

// Voucher APIs
export function getVoucherByShopId(shopId) {
  return request.get(`/voucher/list/${shopId}`)
}

// Seckill APIs
export function getSeckillVoucher(voucherId) {
  return request.get(`/voucher/seckill/${voucherId}`)
}

export function seckillVoucher(voucherId) {
  return request.post(`/voucher-order/seckill/${voucherId}`)
}
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/api/
git commit -m "feat: add Axios request layer with auth interceptors"
```

---

### Task 4: Create Login Page

**Files:**
- Create: `frontend/src/views/Login.vue`

- [ ] **Step 1: Create Login.vue**

```vue
<template>
  <div class="login-container">
    <el-card class="login-card">
      <template #header>
        <h2>黑马点评</h2>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef">
        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" prefix-icon="Phone" />
        </el-form-item>
        <el-form-item prop="code">
          <div class="code-row">
            <el-input v-model="form.code" placeholder="请输入验证码" prefix-icon="Message" />
            <el-button :disabled="countdown > 0" @click="handleSendCode">
              {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleLogin" :loading="loading" class="login-btn">
            登录
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'
import { sendCode, login } from '../api'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const countdown = ref(0)

const form = reactive({
  phone: '',
  code: ''
})

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为6位', trigger: 'blur' }
  ]
}

let timer = null

function handleSendCode() {
  formRef.value.validateField('phone', (valid) => {
    if (valid) {
      sendCode(form.phone).then(() => {
        ElMessage.success('验证码发送成功')
        countdown.value = 60
        timer = setInterval(() => {
          countdown.value--
          if (countdown.value <= 0) {
            clearInterval(timer)
          }
        }, 1000)
      }).catch(() => {
        ElMessage.error('验证码发送失败')
      })
    }
  })
}

function handleLogin() {
  formRef.value.validate((valid) => {
    if (valid) {
      loading.value = true
      login(form).then((res) => {
        if (res.success) {
          userStore.setToken(res.data)
          ElMessage.success('登录成功')
          router.push('/')
        } else {
          ElMessage.error(res.errorMsg || '登录失败')
        }
      }).catch(() => {
        ElMessage.error('登录失败')
      }).finally(() => {
        loading.value = false
      })
    }
  })
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 400px;
}

.login-card h2 {
  text-align: center;
  margin: 0;
  color: #303133;
}

.code-row {
  display: flex;
  gap: 10px;
  width: 100%;
}

.code-row .el-input {
  flex: 1;
}

.login-btn {
  width: 100%;
}
</style>
```

- [ ] **Step 2: Test the login page**

Run: `cd frontend && npm run dev`
Expected: Dev server starts at http://localhost:3000, login page renders correctly

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/Login.vue
git commit -m "feat: add login page with phone and code"
```

---

### Task 5: Create Shop List Page

**Files:**
- Create: `frontend/src/views/ShopList.vue`
- Create: `frontend/src/components/NavBar.vue`

- [ ] **Step 1: Create components/NavBar.vue**

```vue
<template>
  <el-header class="navbar">
    <div class="navbar-content">
      <h1 @click="router.push('/')">黑马点评</h1>
      <div class="navbar-right">
        <span v-if="userStore.token">已登录</span>
        <el-button v-else type="primary" @click="router.push('/login')">登录</el-button>
      </div>
    </div>
  </el-header>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
</script>

<style scoped>
.navbar {
  background: #409eff;
  height: 60px;
  display: flex;
  align-items: center;
}

.navbar-content {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.navbar h1 {
  color: white;
  margin: 0;
  font-size: 20px;
  cursor: pointer;
}

.navbar-right {
  color: white;
}
</style>
```

- [ ] **Step 2: Create views/ShopList.vue**

```vue
<template>
  <div class="shop-list-page">
    <NavBar />
    <div class="main-content">
      <div class="search-bar">
        <el-input v-model="searchName" placeholder="搜索商铺" clearable @keyup.enter="handleSearch">
          <template #append>
            <el-button @click="handleSearch">搜索</el-button>
          </template>
        </el-input>
      </div>
      <div class="shop-type-list">
        <el-tag
          v-for="type in shopTypes"
          :key="type.id"
          :type="currentType === type.id ? '' : 'info'"
          @click="handleTypeChange(type.id)"
          class="type-tag"
        >
          {{ type.name }}
        </el-tag>
      </div>
      <el-row :gutter="20">
        <el-col :span="6" v-for="shop in shops" :key="shop.id">
          <el-card :body-style="{ padding: '0px' }" @click="goToDetail(shop.id)" class="shop-card">
            <img :src="shop.images.split(',')[0]" class="shop-image" />
            <div class="shop-info">
              <h3>{{ shop.name }}</h3>
              <p class="address">{{ shop.address }}</p>
              <p class="price">人均 ¥{{ shop.avgPrice }}</p>
            </div>
          </el-card>
        </el-col>
      </el-row>
      <div class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          @current-change="fetchShops"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import NavBar from '../components/NavBar.vue'
import { getShopList, getShopTypeList } from '../api'

const router = useRouter()
const shops = ref([])
const shopTypes = ref([])
const currentType = ref(null)
const searchName = ref('')
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)

function fetchShops() {
  const params = {
    typeId: currentType.value,
    name: searchName.value,
    current: currentPage.value,
    x: 120.15,
    y: 30.28
  }
  getShopList(params).then((res) => {
    if (res.success) {
      shops.value = res.data
      total.value = res.data.length
    }
  })
}

function fetchShopTypes() {
  getShopTypeList().then((res) => {
    if (res.success) {
      shopTypes.value = res.data
    }
  })
}

function handleSearch() {
  currentPage.value = 1
  fetchShops()
}

function handleTypeChange(typeId) {
  currentType.value = typeId === currentType.value ? null : typeId
  currentPage.value = 1
  fetchShops()
}

function goToDetail(id) {
  router.push(`/shop/${id}`)
}

onMounted(() => {
  fetchShopTypes()
  fetchShops()
})
</script>

<style scoped>
.shop-list-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.search-bar {
  margin-bottom: 20px;
}

.shop-type-list {
  margin-bottom: 20px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.type-tag {
  cursor: pointer;
}

.shop-card {
  margin-bottom: 20px;
  cursor: pointer;
  transition: transform 0.3s;
}

.shop-card:hover {
  transform: translateY(-5px);
}

.shop-image {
  width: 100%;
  height: 200px;
  object-fit: cover;
}

.shop-info {
  padding: 15px;
}

.shop-info h3 {
  margin: 0 0 10px 0;
  font-size: 16px;
  color: #303133;
}

.shop-info .address {
  color: #909399;
  font-size: 14px;
  margin: 5px 0;
}

.shop-info .price {
  color: #f56c6c;
  font-size: 14px;
  margin: 5px 0 0 0;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>
```

- [ ] **Step 3: Test shop list page**

Run: `cd frontend && npm run dev`
Expected: Shop list page renders with search bar, type filters, and shop cards

- [ ] **Step 4: Commit**

```bash
git add frontend/src/views/ShopList.vue frontend/src/components/NavBar.vue
git commit -m "feat: add shop list page with search and type filter"
```

---

### Task 6: Create Shop Detail Page

**Files:**
- Create: `frontend/src/views/ShopDetail.vue`

- [ ] **Step 1: Create ShopDetail.vue**

```vue
<template>
  <div class="shop-detail-page">
    <NavBar />
    <div class="main-content" v-if="shop">
      <el-card class="shop-card">
        <div class="shop-header">
          <el-carousel height="400px" class="shop-carousel">
            <el-carousel-item v-for="(img, index) in shop.images.split(',')" :key="index">
              <img :src="img" class="carousel-image" />
            </el-carousel-item>
          </el-carousel>
          <div class="shop-meta">
            <h1>{{ shop.name }}</h1>
            <p class="address">
              <el-icon><Location /></el-icon>
              {{ shop.address }}
            </p>
            <p class="hours">
              <el-icon><Clock /></el-icon>
              营业时间：{{ shop.openHours }}
            </p>
            <p class="price">
              人均消费：<span class="price-value">¥{{ shop.avgPrice }}</span>
            </p>
            <p class="score">
              评分：<el-rate v-model="score" disabled show-score />
            </p>
          </div>
        </div>
      </el-card>

      <el-card class="voucher-card" v-if="vouchers.length > 0">
        <template #header>
          <h3>优惠券</h3>
        </template>
        <div v-for="voucher in vouchers" :key="voucher.id" class="voucher-item">
          <div class="voucher-info">
            <span class="voucher-title">{{ voucher.title }}</span>
            <span class="voucher-subtitle">{{ voucher.subTitle }}</span>
          </div>
          <div class="voucher-price">
            <span class="pay-price">¥{{ voucher.payValue / 100 }}</span>
            <span class="actual-value">抵扣¥{{ voucher.actualValue / 100 }}</span>
          </div>
          <el-button
            v-if="voucher.type === 1"
            type="danger"
            @click="goToSeckill(voucher.id)"
          >
            秒杀
          </el-button>
          <el-button v-else type="primary" @click="handleBuy(voucher.id)">
            购买
          </el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Location, Clock } from '@element-plus/icons-vue'
import NavBar from '../components/NavBar.vue'
import { getShopById, getVoucherByShopId } from '../api'

const route = useRoute()
const router = useRouter()
const shop = ref(null)
const vouchers = ref([])

const score = computed(() => {
  return shop.value ? shop.value.score / 10 : 0
})

function fetchShop() {
  getShopById(route.params.id).then((res) => {
    if (res.success) {
      shop.value = res.data
    }
  })
}

function fetchVouchers() {
  getVoucherByShopId(route.params.id).then((res) => {
    if (res.success) {
      vouchers.value = res.data
    }
  })
}

function goToSeckill(voucherId) {
  router.push(`/seckill/${voucherId}`)
}

function handleBuy(voucherId) {
  ElMessage.info('普通优惠券购买功能开发中')
}

onMounted(() => {
  fetchShop()
  fetchVouchers()
})
</script>

<style scoped>
.shop-detail-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.main-content {
  max-width: 1000px;
  margin: 0 auto;
  padding: 20px;
}

.shop-card {
  margin-bottom: 20px;
}

.shop-header {
  display: flex;
  gap: 20px;
}

.shop-carousel {
  width: 500px;
  flex-shrink: 0;
}

.carousel-image {
  width: 100%;
  height: 400px;
  object-fit: cover;
}

.shop-meta {
  flex: 1;
}

.shop-meta h1 {
  margin: 0 0 20px 0;
  font-size: 24px;
}

.shop-meta p {
  margin: 10px 0;
  color: #606266;
  display: flex;
  align-items: center;
  gap: 8px;
}

.price-value {
  color: #f56c6c;
  font-size: 20px;
  font-weight: bold;
}

.voucher-card h3 {
  margin: 0;
}

.voucher-item {
  display: flex;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #ebeef5;
}

.voucher-item:last-child {
  border-bottom: none;
}

.voucher-info {
  flex: 1;
}

.voucher-title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  display: block;
}

.voucher-subtitle {
  font-size: 14px;
  color: #909399;
}

.voucher-price {
  margin: 0 20px;
  text-align: right;
}

.pay-price {
  font-size: 20px;
  color: #f56c6c;
  font-weight: bold;
  display: block;
}

.actual-value {
  font-size: 12px;
  color: #909399;
}
</style>
```

- [ ] **Step 2: Test shop detail page**

Run: `cd frontend && npm run dev`
Expected: Shop detail page shows images, info, and vouchers

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/ShopDetail.vue
git commit -m "feat: add shop detail page with vouchers"
```

---

### Task 7: Create Seckill Page

**Files:**
- Create: `frontend/src/views/Seckill.vue`

- [ ] **Step 1: Create Seckill.vue**

```vue
<template>
  <div class="seckill-page">
    <NavBar />
    <div class="main-content" v-if="voucher">
      <el-card class="seckill-card">
        <div class="seckill-header">
          <h1>{{ voucher.title }}</h1>
          <p class="subtitle">{{ voucher.subTitle }}</p>
        </div>
        <div class="seckill-info">
          <div class="price-section">
            <span class="seckill-price">秒杀价：¥{{ voucher.payValue / 100 }}</span>
            <span class="original-price">原价：¥{{ voucher.actualValue / 100 }}</span>
          </div>
          <div class="stock-section">
            <span class="stock-label">剩余库存：</span>
            <span class="stock-value" :class="{ 'low-stock': stock < 10 }">{{ stock }}</span>
          </div>
          <div class="time-section" v-if="!isStarted">
            <p>距离开始还有：</p>
            <div class="countdown">
              <span class="time-unit">{{ countdown.hours }}时</span>
              <span class="time-unit">{{ countdown.minutes }}分</span>
              <span class="time-unit">{{ countdown.seconds }}秒</span>
            </div>
          </div>
          <div class="time-section" v-else-if="!isEnded">
            <p class="active-label">秒杀进行中</p>
          </div>
          <div class="time-section" v-else>
            <p class="ended-label">秒杀已结束</p>
          </div>
        </div>
        <el-button
          type="danger"
          size="large"
          :disabled="!isStarted || isEnded || stock <= 0 || ordering"
          :loading="ordering"
          @click="handleSeckill"
          class="seckill-btn"
        >
          {{ stock <= 0 ? '已售罄' : (isEnded ? '已结束' : '立即秒杀') }}
        </el-button>
      </el-card>

      <el-card class="rules-card">
        <template #header>
          <h3>秒杀规则</h3>
        </template>
        <ul>
          <li>每位用户限购一件</li>
          <li>秒杀成功后请在30分钟内完成支付</li>
          <li>逾期未支付订单将自动取消</li>
        </ul>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import NavBar from '../components/NavBar.vue'
import { getSeckillVoucher, seckillVoucher } from '../api'

const route = useRoute()
const voucher = ref(null)
const stock = ref(0)
const ordering = ref(false)
const isStarted = ref(false)
const isEnded = ref(false)
const countdown = reactive({ hours: 0, minutes: 0, seconds: 0 })

let timer = null

function fetchVoucher() {
  getSeckillVoucher(route.params.id).then((res) => {
    if (res.success) {
      voucher.value = res.data
      stock.value = res.data.stock
      updateStatus()
      startCountdown()
    }
  })
}

function updateStatus() {
  const now = new Date()
  const beginTime = new Date(voucher.value.beginTime)
  const endTime = new Date(voucher.value.endTime)

  isStarted.value = now >= beginTime
  isEnded.value = now >= endTime
}

function startCountdown() {
  if (timer) clearInterval(timer)

  timer = setInterval(() => {
    const now = new Date()
    const target = isStarted.value ? new Date(voucher.value.endTime) : new Date(voucher.value.beginTime)
    const diff = target - now

    if (diff <= 0) {
      updateStatus()
      if (isEnded.value) {
        clearInterval(timer)
        return
      }
    }

    const totalSeconds = Math.max(0, Math.floor(diff / 1000))
    countdown.hours = Math.floor(totalSeconds / 3600)
    countdown.minutes = Math.floor((totalSeconds % 3600) / 60)
    countdown.seconds = totalSeconds % 60
  }, 1000)
}

function handleSeckill() {
  ordering.value = true
  seckillVoucher(route.params.id).then((res) => {
    if (res.success) {
      ElMessage.success('秒杀成功！请尽快完成支付')
      stock.value--
    } else {
      ElMessage.error(res.errorMsg || '秒杀失败')
    }
  }).catch(() => {
    ElMessage.error('秒杀失败，请稍后重试')
  }).finally(() => {
    ordering.value = false
  })
}

onMounted(() => {
  fetchVoucher()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.seckill-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.main-content {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
}

.seckill-card {
  margin-bottom: 20px;
  text-align: center;
}

.seckill-header h1 {
  margin: 0 0 10px 0;
  font-size: 24px;
  color: #303133;
}

.subtitle {
  color: #909399;
  margin-bottom: 20px;
}

.seckill-info {
  margin-bottom: 30px;
}

.price-section {
  margin-bottom: 20px;
}

.seckill-price {
  font-size: 32px;
  color: #f56c6c;
  font-weight: bold;
  margin-right: 20px;
}

.original-price {
  font-size: 16px;
  color: #909399;
  text-decoration: line-through;
}

.stock-section {
  margin-bottom: 20px;
}

.stock-label {
  font-size: 16px;
  color: #606266;
}

.stock-value {
  font-size: 24px;
  font-weight: bold;
  color: #67c23a;
}

.low-stock {
  color: #f56c6c;
}

.time-section {
  margin-bottom: 20px;
}

.time-section p {
  font-size: 16px;
  color: #606266;
  margin-bottom: 10px;
}

.countdown {
  display: flex;
  justify-content: center;
  gap: 10px;
}

.time-unit {
  background: #409eff;
  color: white;
  padding: 10px 20px;
  border-radius: 5px;
  font-size: 20px;
  font-weight: bold;
}

.active-label {
  color: #67c23a;
  font-size: 20px;
  font-weight: bold;
}

.ended-label {
  color: #909399;
  font-size: 20px;
}

.seckill-btn {
  width: 200px;
  height: 50px;
  font-size: 18px;
}

.rules-card h3 {
  margin: 0;
}

.rules-card ul {
  padding-left: 20px;
  color: #606266;
}

.rules-card li {
  margin-bottom: 10px;
}
</style>
```

- [ ] **Step 2: Test seckill page**

Run: `cd frontend && npm run dev`
Expected: Seckill page shows countdown, stock, and seckill button

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/Seckill.vue
git commit -m "feat: add seckill page with countdown and stock"
```

---

### Task 8: Update Backend CORS Configuration

**Files:**
- Create: `frontend/public/favicon.ico`
- Modify: `src/main/java/com/hmdp/config/WebExceptionAdvice.java`

- [ ] **Step 1: Add CORS configuration to backend**

Check if WebExceptionAdvice.java exists and add CORS support, or create a new CorsConfig.java:

```java
package com.hmdp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");
        config.setAllowCredentials(true);
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
```

- [ ] **Step 2: Test full application**

Run: `cd frontend && npm run dev` and `mvn spring-boot:run` in backend
Expected: Frontend can make API calls to backend without CORS errors

- [ ] **Step 3: Commit**

```bash
git add frontend/public/ src/main/java/com/hmdp/config/CorsConfig.java
git commit -m "feat: add CORS configuration for frontend"
```

---

### Task 9: Build and Test

- [ ] **Step 1: Build frontend for production**

Run: `cd frontend && npm run build`
Expected: Build succeeds, dist/ folder created

- [ ] **Step 2: Test production build**

Run: `cd frontend && npm run preview`
Expected: Production preview works at http://localhost:4173

- [ ] **Step 3: Final commit**

```bash
git add .
git commit -m "feat: complete Vue 3 frontend implementation"
```

---

## Summary

This plan creates a complete Vue 3 frontend with:
- Login page with phone + code authentication
- Shop list page with search and type filtering
- Shop detail page with voucher display
- Seckill page with countdown and stock management
- Proper routing with auth guards
- API layer with token interceptors
- Element Plus UI components

The frontend runs on port 3000 and proxies API requests to the backend at port 8081.
