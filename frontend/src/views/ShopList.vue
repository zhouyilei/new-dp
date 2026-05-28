<template>
  <div class="shop-type-page">
    <NavBar />
    <div class="main-content">
      <h2 class="page-title">商户分类</h2>
      <el-row :gutter="20">
        <el-col :span="6" v-for="type in shopTypes" :key="type.id">
          <el-card :body-style="{ padding: '0px' }" @click="goToShopList(type.id)" class="type-card">
            <div class="type-icon-wrapper">
              <img :src="type.icon" class="type-icon" @error="handleImageError" />
            </div>
            <div class="type-info">
              <h3>{{ type.name }}</h3>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import NavBar from '../components/NavBar.vue'
import { getShopTypeList } from '../api'

const router = useRouter()
const shopTypes = ref([])

function fetchShopTypes() {
  getShopTypeList().then((res) => {
    if (res.success) {
      shopTypes.value = res.data
    }
  }).catch(() => {
    ElMessage.error('加载商铺类型失败')
  })
}

function goToShopList(typeId) {
  router.push(`/shops/${typeId}`)
}

function handleImageError(e) {
  e.target.src = 'https://via.placeholder.com/150x150?text=No+Image'
}

onMounted(() => {
  fetchShopTypes()
})
</script>

<style scoped>
.shop-type-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.page-title {
  margin: 0 0 20px 0;
  font-size: 24px;
  color: #303133;
}

.type-card {
  margin-bottom: 20px;
  cursor: pointer;
  transition: transform 0.3s;
}

.type-card:hover {
  transform: translateY(-5px);
}

.type-icon-wrapper {
  width: 100%;
  height: 150px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  overflow: hidden;
}

.type-icon {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.type-info {
  padding: 15px;
  text-align: center;
}

.type-info h3 {
  margin: 0;
  font-size: 18px;
  color: #303133;
}
</style>
