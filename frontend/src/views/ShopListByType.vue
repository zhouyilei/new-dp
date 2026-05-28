<template>
  <div class="shop-list-page">
    <NavBar />
    <div class="main-content">
      <div class="page-header">
        <el-button @click="router.back()" :icon="ArrowLeft">返回</el-button>
        <h2 class="page-title">{{ typeName }}商户</h2>
      </div>
      <div class="search-bar">
        <el-input v-model="searchName" placeholder="搜索商铺" clearable @keyup.enter="handleSearch">
          <template #append>
            <el-button @click="handleSearch">搜索</el-button>
          </template>
        </el-input>
      </div>
      <el-row :gutter="20">
        <el-col :span="6" v-for="shop in shops" :key="shop.id">
          <el-card :body-style="{ padding: '0px' }" @click="goToDetail(shop.id)" class="shop-card">
            <img :src="(shop.images || '').split(',')[0]" class="shop-image" />
            <div class="shop-info">
              <h3>{{ shop.name }}</h3>
              <p class="address">{{ shop.address }}</p>
              <p class="price">人均 ¥{{ shop.avgPrice }}</p>
            </div>
          </el-card>
        </el-col>
      </el-row>
      <div v-if="shops.length === 0" class="empty-tip">
        <el-empty description="暂无商户数据" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import NavBar from '../components/NavBar.vue'
import { getShopList, searchShop } from '../api'

const router = useRouter()
const route = useRoute()
const shops = ref([])
const searchName = ref('')
const typeName = ref('')

const typeId = route.params.id

function fetchShops() {
  const params = {
    typeId: typeId,
    current: 1
  }
  getShopList(params).then((res) => {
    if (res.success) {
      shops.value = res.data
    }
  }).catch(() => {
    ElMessage.error('加载商铺列表失败')
  })
}

function handleSearch() {
  if (searchName.value.trim()) {
    searchShop(searchName.value, 1).then((res) => {
      if (res.success) {
        shops.value = res.data
      }
    }).catch(() => {
      ElMessage.error('搜索商铺失败')
    })
  } else {
    fetchShops()
  }
}

function goToDetail(id) {
  router.push(`/shop/${id}`)
}

onMounted(() => {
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

.page-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

.search-bar {
  margin-bottom: 20px;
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

.empty-tip {
  margin-top: 50px;
}
</style>
