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
            <img :src="(shop.images || '').split(',')[0]" class="shop-image" />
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
    size: pageSize.value,
    x: 120.15,
    y: 30.28
  }
  getShopList(params).then((res) => {
    if (res.success) {
      shops.value = res.data
      total.value = res.data.length
    }
  }).catch(() => {
    ElMessage.error('加载商铺列表失败')
  })
}

function fetchShopTypes() {
  getShopTypeList().then((res) => {
    if (res.success) {
      shopTypes.value = res.data
    }
  }).catch(() => {
    ElMessage.error('加载商铺类型失败')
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
