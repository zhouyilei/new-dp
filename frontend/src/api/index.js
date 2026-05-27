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
