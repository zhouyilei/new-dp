import { reactive } from 'vue'

let seq = 1

export const toastState = reactive({
  items: []
})

export function showToast(message, type = 'info', duration = 3200) {
  const id = seq++
  toastState.items.push({ id, message, type })
  if (duration > 0) {
    window.setTimeout(() => removeToast(id), duration)
  }
  return id
}

export function removeToast(id) {
  const idx = toastState.items.findIndex((i) => i.id === id)
  if (idx !== -1) toastState.items.splice(idx, 1)
}

export const toast = {
  success: (msg, duration) => showToast(msg, 'success', duration),
  error: (msg, duration) => showToast(msg, 'error', duration ?? 4000),
  warning: (msg, duration) => showToast(msg, 'warning', duration),
  info: (msg, duration) => showToast(msg, 'info', duration)
}
