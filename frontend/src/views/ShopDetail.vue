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
              评分：<el-rate :model-value="score" disabled show-score />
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
            v-if="voucher.type === 2"
            type="danger"
            @click="goToSeckill(voucher)"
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
  }).catch(() => {
    ElMessage.error('加载商铺信息失败')
  })
}

function fetchVouchers() {
  getVoucherByShopId(route.params.id).then((res) => {
    if (res.success) {
      vouchers.value = res.data
    }
  }).catch(() => {
    ElMessage.error('加载优惠券失败')
  })
}

function goToSeckill(voucher) {
  router.push({
    path: `/seckill/${voucher.id}`,
    query: {
      title: voucher.title,
      subTitle: voucher.subTitle,
      payValue: voucher.payValue,
      actualValue: voucher.actualValue,
      stock: voucher.stock,
      beginTime: voucher.beginTime,
      endTime: voucher.endTime
    }
  })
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
