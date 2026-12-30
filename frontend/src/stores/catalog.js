import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchShopTypes } from '@/api/shop'

export const useCatalogStore = defineStore('catalog', () => {
  const types = ref([])
  const typesLoaded = ref(false)
  const typesLoading = ref(false)
  const lastVoucherMap = ref({})

  async function loadTypes(force = false) {
    if (typesLoaded.value && !force) return types.value
    if (typesLoading.value) return types.value
    typesLoading.value = true
    try {
      const res = await fetchShopTypes()
      if (res?.success && Array.isArray(res.data)) {
        types.value = res.data
        typesLoaded.value = true
      }
    } finally {
      typesLoading.value = false
    }
    return types.value
  }

  function cacheVoucher(voucher, shop) {
    if (!voucher?.id) return
    lastVoucherMap.value[String(voucher.id)] = { voucher, shop: shop || null }
  }

  function getCachedVoucher(id) {
    return lastVoucherMap.value[String(id)] || null
  }

  function findTypeName(typeId) {
    const match = types.value.find((t) => String(t.id) === String(typeId))
    return match?.name || ''
  }

  return {
    types,
    typesLoaded,
    typesLoading,
    loadTypes,
    cacheVoucher,
    getCachedVoucher,
    findTypeName
  }
})
