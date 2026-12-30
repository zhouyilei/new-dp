export const PHONE_REGEX = /^1([38][0-9]|4[579]|5[0-3,5-9]|6[6]|7[0135678]|9[89])\d{8}$/
export const CODE_REGEX = /^[a-zA-Z\d]{6}$/

/**
 * Format cents to yuan string, omitting .00 for whole numbers.
 */
export function formatYuan(cents) {
  if (cents == null || Number.isNaN(Number(cents))) return '0'
  const val = Number(cents) / 100
  return Number.isInteger(val) ? String(val) : val.toFixed(2).replace(/\.?0+$/, '')
}

/**
 * Backend stores score * 10 (e.g. 47 => 4.7).
 */
export function formatScore(score) {
  if (score == null || Number.isNaN(Number(score))) return '0.0'
  return (Number(score) / 10).toFixed(1)
}

/**
 * Safely parse comma-separated image string (handles trailing commas and whitespace).
 */
export function parseImages(images) {
  if (!images || typeof images !== 'string') return []
  return images
    .split(',')
    .map((s) => s.trim())
    .filter((s) => /^https?:\/\//i.test(s) || s.startsWith('/'))
}

/**
 * Normalize voucher rules text (handles escaped literal \n and stray backslashes from SQL dump).
 */
export function parseRules(rules) {
  if (!rules || typeof rules !== 'string') return []
  return rules
    .replace(/\\r\\n|\\n/g, '\n')
    .replace(/\\(?=[\u4e00-\u9fa5])/g, '\n')
    .split(/\n+/)
    .map((line) => line.replace(/^\\+/, '').trim())
    .filter(Boolean)
}

/**
 * Format compact numbers (e.g. 12035 => 1.2万).
 */
export function formatCount(num) {
  const n = Number(num || 0)
  if (n >= 10000) return `${(n / 10000).toFixed(1).replace(/\.0$/, '')}万`
  return n.toLocaleString('zh-CN')
}

/**
 * Format timestamp string cleanly for display.
 */
export function formatDateTime(str) {
  if (!str) return ''
  const d = new Date(str)
  if (Number.isNaN(d.getTime())) return String(str).replace('T', ' ').slice(0, 16)
  const pad = (v) => String(v).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/**
 * Compute discount rate string (e.g. 8折).
 */
export function formatDiscount(payValue, actualValue) {
  if (!actualValue || !payValue || payValue >= actualValue) return ''
  const fold = (Number(payValue) / Number(actualValue)) * 10
  return `${fold.toFixed(1).replace(/\.0$/, '')}折`
}

/**
 * Map backend shop type names to clean icon keys & accent palette.
 */
export function getCategoryMeta(name = '') {
  if (name.includes('美食') || name.includes('餐')) return { icon: 'utensils', tint: '#FDF1ED', color: '#D9482C' }
  if (name.includes('KTV')) return { icon: 'mic', tint: '#F3EEFC', color: '#6E49C9' }
  if (name.includes('美发') || name.includes('丽人')) return { icon: 'scissors', tint: '#FDEFF4', color: '#C84375' }
  if (name.includes('健身')) return { icon: 'dumbbell', tint: '#EBF6F3', color: '#167A65' }
  if (name.includes('按摩') || name.includes('足疗')) return { icon: 'leaf', tint: '#EEF6EC', color: '#397B35' }
  if (name.includes('SPA') || name.includes('美容')) return { icon: 'sparkle', tint: '#FDF5E6', color: '#B77812' }
  if (name.includes('亲子')) return { icon: 'smile', tint: '#ECF4FD', color: '#2B6EC8' }
  if (name.includes('酒吧')) return { icon: 'wine', tint: '#F8EFF0', color: '#A33845' }
  if (name.includes('轰趴')) return { icon: 'party', tint: '#FFF2E6', color: '#C9631B' }
  if (name.includes('美睫') || name.includes('美甲')) return { icon: 'gem', tint: '#F5EFFC', color: '#8A48B8' }
  return { icon: 'store', tint: '#F3EEE6', color: '#5C554D' }
}

/**
 * Build a warm local SVG placeholder data URI so broken external photos never look ugly.
 */
export function buildFallbackImage(label = '拾味好店') {
  const safe = String(label).slice(0, 8).replace(/[<>&"']/g, '')
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="800" height="600" viewBox="0 0 800 600">
    <defs>
      <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#F6ECE1"/>
        <stop offset="100%" stop-color="#E7D8C7"/>
      </linearGradient>
    </defs>
    <rect width="800" height="600" fill="url(#g)"/>
    <circle cx="650" cy="140" r="110" fill="#E04F33" fill-opacity="0.1"/>
    <circle cx="160" cy="490" r="140" fill="#167A65" fill-opacity="0.08"/>
    <text x="400" y="295" text-anchor="middle" font-family="sans-serif" font-size="38" font-weight="700" fill="#5C554D">${safe}</text>
    <text x="400" y="340" text-anchor="middle" font-family="sans-serif" font-size="18" fill="#8C8379">图片暂不可用 · 精选本地商户</text>
  </svg>`
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`
}

/**
 * Compute seckill lifecycle state relative to current timestamp.
 */
export function getSeckillStatus(beginTime, endTime, stock, nowMs = Date.now()) {
  const start = beginTime ? new Date(beginTime).getTime() : 0
  const end = endTime ? new Date(endTime).getTime() : Infinity
  const hasStock = Number(stock) > 0

  if (!hasStock) return { state: 'sold_out', label: '已售罄', target: end }
  if (start && nowMs < start) return { state: 'upcoming', label: '即将开抢', target: start }
  if (end && nowMs >= end) return { state: 'ended', label: '已结束', target: end }
  return { state: 'active', label: '秒杀进行中', target: end }
}
