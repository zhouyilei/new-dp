<template>
  <div class="login-shell">
    <div class="login-frame">
      <!-- Left Editorial Showcase -->
      <section class="login-visual">
        <RouterLink to="/" class="visual-brand">
          <svg viewBox="0 0 36 36" width="30" height="30">
            <rect width="36" height="36" rx="10" fill="#FFF5F1" />
            <path d="M11 22c0-5 4-9 9-9 2 0 4 .7 5.5 2-1.5 5-5.5 9-10.5 9-1.5 0-2.8-.7-4-2z" fill="#E04F33" />
            <circle cx="14" cy="21" r="2" fill="#FFF5F1" />
          </svg>
          <strong>拾味 · 城市生活</strong>
        </RouterLink>

        <div class="visual-copy">
          <h1>每一顿值得记录的烟火气，都在这里。</h1>
          <p>登录后即可参与限时秒杀抢购、每日签到累计连续打卡天数，并自动保持会话续期。</p>
        </div>

        <ul class="visual-points">
          <li>
            <AppIcon name="bolt" :size="16" />
            <span>Redis Lua 原子校验库存，毫秒级响应</span>
          </li>
          <li>
            <AppIcon name="shield" :size="16" />
            <span>Token 自动续期拦截器，安全无感登录态</span>
          </li>
          <li>
            <AppIcon name="calendar" :size="16" />
            <span>Redis Bitmap 签到，轻松统计连续打卡</span>
          </li>
        </ul>
      </section>

      <!-- Right Login Form -->
      <section class="login-panel">
        <div class="panel-top">
          <RouterLink to="/" class="back-link">
            <AppIcon name="arrow-left" :size="15" />
            返回首页
          </RouterLink>
        </div>

        <div class="form-head">
          <h2>欢迎回来</h2>
          <p>未注册手机号验证通过后将自动创建账号</p>
        </div>

        <form class="login-form" @submit.prevent="onSubmit">
          <div class="field">
            <label class="field-label" for="phone">手机号码</label>
            <div class="input-wrap">
              <AppIcon name="phone" :size="16" class="field-icon" />
              <input
                id="phone"
                v-model="phone"
                type="tel"
                maxlength="11"
                class="input with-icon tabular"
                placeholder="请输入 11 位大陆手机号"
                autocomplete="tel"
              />
            </div>
            <span v-if="phoneError" class="field-error">{{ phoneError }}</span>
          </div>

          <div class="field">
            <label class="field-label" for="code">验证码</label>
            <div class="code-row">
              <div class="input-wrap">
                <AppIcon name="shield" :size="16" class="field-icon" />
                <input
                  id="code"
                  v-model="code"
                  type="text"
                  maxlength="6"
                  class="input with-icon tabular"
                  placeholder="6 位验证码"
                  autocomplete="one-time-code"
                />
              </div>
              <button
                type="button"
                class="btn btn-secondary code-btn tabular"
                :disabled="countdown > 0 || sending"
                @click="onSendCode"
              >
                <span v-if="sending" class="spinner"></span>
                <template v-else>{{ countdown > 0 ? `${countdown}s 后重试` : '获取验证码' }}</template>
              </button>
            </div>
            <span v-if="codeError" class="field-error">{{ codeError }}</span>
          </div>

          <button type="submit" class="btn btn-primary btn-lg submit-btn" :disabled="submitting">
            <span v-if="submitting" class="spinner"></span>
            {{ submitting ? '登录中…' : '登录 / 注册' }}
          </button>
        </form>

        <div class="dev-helper">
          <div class="dh-head">
            <strong>本地调试提示</strong>
            <button type="button" class="quick-fill" @click="fillDemoPhone">填入测试号</button>
          </div>
          <p>
            验证码保存在 Redis 中且会打印在后端控制台日志（<code>DEBUG</code> 级别），也可执行：
          </p>
          <pre class="cmd-box">docker exec -e REDISCLI_AUTH=123321 newDP-redis redis-cli GET login:code:{{ phone || '13686869696' }}</pre>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { sendLoginCode } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { CODE_REGEX, PHONE_REGEX } from '@/utils/format'
import { toast } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const phone = ref('')
const code = ref('')
const phoneError = ref('')
const codeError = ref('')
const sending = ref(false)
const submitting = ref(false)
const countdown = ref(0)
let timer = null

function validatePhone() {
  if (!PHONE_REGEX.test(phone.value.trim())) {
    phoneError.value = '请输入正确的 11 位手机号码'
    return false
  }
  phoneError.value = ''
  return true
}

function validateCode() {
  if (!CODE_REGEX.test(code.value.trim())) {
    codeError.value = '请输入 6 位数字或字母验证码'
    return false
  }
  codeError.value = ''
  return true
}

function fillDemoPhone() {
  phone.value = '13686869696'
  phoneError.value = ''
}

async function onSendCode() {
  if (!validatePhone()) return
  sending.value = true
  try {
    const res = await sendLoginCode(phone.value.trim())
    if (res?.success) {
      toast.success('验证码已生成，请在后端日志或 Redis 中查看')
      countdown.value = 60
      timer = window.setInterval(() => {
        countdown.value -= 1
        if (countdown.value <= 0) {
          window.clearInterval(timer)
          timer = null
        }
      }, 1000)
    } else {
      toast.error(res?.errorMsg || '发送验证码失败')
    }
  } finally {
    sending.value = false
  }
}

async function onSubmit() {
  const okPhone = validatePhone()
  const okCode = validateCode()
  if (!okPhone || !okCode) return

  submitting.value = true
  try {
    const res = await auth.login(phone.value.trim(), code.value.trim())
    if (res?.success) {
      toast.success('登录成功')
      const redirect = String(route.query.redirect || '/')
      router.replace(redirect.startsWith('/') ? redirect : '/')
    } else {
      toast.error(res?.errorMsg || '验证码错误或已过期')
    }
  } finally {
    submitting.value = false
  }
}

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.login-shell {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 18px;
  background:
    radial-gradient(640px 420px at 14% 12%, rgba(224, 79, 51, 0.14), transparent 60%),
    radial-gradient(620px 400px at 88% 88%, rgba(22, 122, 101, 0.12), transparent 58%),
    var(--bg-canvas);
}

.login-frame {
  width: 100%;
  max-width: 960px;
  display: grid;
  grid-template-columns: 1fr 1.05fr;
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-lg);
}

.login-visual {
  padding: 40px 36px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 32px;
  background:
    radial-gradient(360px 260px at 90% 10%, rgba(255, 209, 102, 0.24), transparent 65%),
    linear-gradient(155deg, #e04f33 0%, #b5341c 100%);
  color: #fff;
}

.visual-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-size: 17px;
  font-weight: 800;
}

.visual-copy h1 {
  margin: 0 0 14px;
  font-size: 30px;
  line-height: 1.25;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.visual-copy p {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.65;
  color: rgba(255, 255, 255, 0.86);
}

.visual-points {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.visual-points li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.92);
}

.login-panel {
  padding: 32px 40px 36px;
  display: flex;
  flex-direction: column;
}

.panel-top {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 18px;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: var(--text-muted);
  font-weight: 600;
}
.back-link:hover {
  color: var(--brand);
}

.form-head h2 {
  margin: 0 0 6px;
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.02em;
}
.form-head p {
  margin: 0 0 24px;
  font-size: 14px;
  color: var(--text-muted);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.input-wrap {
  position: relative;
  flex: 1;
}
.field-icon {
  position: absolute;
  left: 13px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--text-muted);
  pointer-events: none;
}
.input.with-icon {
  padding-left: 38px;
}

.code-row {
  display: flex;
  gap: 10px;
}
.code-btn {
  height: 44px;
  min-width: 118px;
  border-radius: var(--radius-sm);
}

.submit-btn {
  width: 100%;
  margin-top: 4px;
}

.dev-helper {
  margin-top: 26px;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  background: var(--bg-canvas);
  border: 1px dashed var(--border-default);
}

.dh-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 12.5px;
}

.quick-fill {
  border: none;
  background: var(--brand-soft);
  color: var(--brand);
  font-size: 12px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: var(--radius-pill);
  cursor: pointer;
}

.dev-helper p {
  margin: 0 0 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.cmd-box {
  margin: 0;
  padding: 9px 10px;
  border-radius: var(--radius-xs);
  background: var(--bg-ink);
  color: #f4efe8;
  font-family: var(--font-mono);
  font-size: 11px;
  overflow-x: auto;
  white-space: pre;
}

@media (max-width: 820px) {
  .login-frame {
    grid-template-columns: 1fr;
  }
  .login-visual {
    padding: 28px 24px;
    gap: 20px;
  }
  .login-panel {
    padding: 26px 22px 30px;
  }
}
</style>
