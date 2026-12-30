import http from './http'

export function fetchShopVouchers(shopId) {
  return http.get(`/voucher/list/${shopId}`)
}

export function submitSeckillOrder(voucherId) {
  return http.post(`/voucher-order/seckill/${voucherId}`)
}

export function createSeckillVoucher(payload) {
  return http.post('/voucher/seckill', payload)
}

export function createNormalVoucher(payload) {
  return http.post('/voucher', payload)
}

export function fetchMyOrders() {
  return http.get('/voucher-order/mine')
}

export function payVoucherOrder(orderId, payType = 1) {
  return http.post(`/voucher-order/${orderId}/pay`, null, { params: { payType } })
}

export function cancelVoucherOrder(orderId) {
  return http.post(`/voucher-order/${orderId}/cancel`)
}
