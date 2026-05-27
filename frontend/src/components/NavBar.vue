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
