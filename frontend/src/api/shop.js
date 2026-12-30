import http from './http'

export function fetchShopTypes() {
  return http.get('/shop-type/list')
}

export function fetchShopsByType({ typeId, current = 1, x, y }) {
  const params = { typeId, current }
  if (x != null && y != null) {
    params.x = x
    params.y = y
  }
  return http.get('/shop/of/type', { params })
}

export function searchShopsByName({ name = '', current = 1 }) {
  return http.get('/shop/of/name', { params: { name, current } })
}

export function fetchShopDetail(id) {
  return http.get(`/shop/${id}`)
}

export function createShop(payload) {
  return http.post('/shop', payload)
}

export function updateShop(payload) {
  return http.put('/shop', payload)
}
