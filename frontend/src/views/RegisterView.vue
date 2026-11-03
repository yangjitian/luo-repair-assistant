<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { sendEmailCode } from '@/api/auth'
import { ApiError } from '@/api/request'
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import AppInput from '@/components/base/AppInput.vue'
import AuthShell from '@/components/auth/AuthShell.vue'
import { useUserStore } from '@/stores/user'

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d).{8,64}$/
const CODE_RE = /^\d{6}$/
const RESEND_SECONDS = 60

const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  userAccount: '',
  code: '',
  password: '',
  confirmPassword: '',
  displayName: '',
})
const errors = reactive({
  userAccount: '',
  code: '',
  password: '',
  confirmPassword: '',
  displayName: '',
})
const submitting = ref(false)
const alert = ref<string>('')

const sendingCode = ref(false)
const countdown = ref(0)
const resendReadyNotice = ref(false)
let countdownTimer: number | undefined

const fieldIds: Record<keyof typeof errors, string> = {
  userAccount: 'register-account',
  code: 'register-code',
  password: 'register-password',
  confirmPassword: 'register-confirm',
  displayName: 'register-name',
}

const codeButtonText = computed(() => {
  if (countdown.value > 0) {
    return `${countdown.value}s 后重发`
  }
  return sendingCode.value ? '发送中…' : '获取验证码'
})

/** 密码规则清单：实时更新，文字 + 对勾/短横 + 状态文字 */
const passwordRules = computed(() => [
  { label: '至少 8 位', ok: form.password.length >= 8 && form.password.length <= 64 },
  { label: '包含字母', ok: /[A-Za-z]/.test(form.password) },
  { label: '包含数字', ok: /\d/.test(form.password) },
])

function validateAccount(value: string): string {
  if (!value) {
    return '请输入登录邮箱'
  }
  if (!EMAIL_RE.test(value)) {
    return '邮箱格式不正确'
  }
  if (value.length > 254) {
    return '邮箱不能超过 254 个字符'
  }
  return ''
}

function validatePassword(value: string): string {
  if (!value) {
    return '请输入密码'
  }
  return PASSWORD_RE.test(value) ? '' : '密码需为 8-64 位，且同时包含字母和数字'
}

function validateCode(value: string): string {
  if (!value) {
    return '请输入邮箱验证码'
  }
  return CODE_RE.test(value) ? '' : '验证码为 6 位数字'
}

function validateConfirmPassword(value: string): string {
  return value === form.password ? '' : '两次输入的密码不一致'
}

function validateDisplayName(value: string): string {
  return value.length > 64 ? '昵称不能超过 64 个字符' : ''
}

function validateField(field: keyof typeof errors) {
  if (field === 'userAccount') {
    errors.userAccount = validateAccount(form.userAccount)
  } else if (field === 'code') {
    errors.code = validateCode(form.code)
  } else if (field === 'password') {
    errors.password = validatePassword(form.password)
    // 改密码后「两次是否一致」立刻失效，跟着重算，避免留下过期的错误提示
    if (form.confirmPassword) {
      errors.confirmPassword = validateConfirmPassword(form.confirmPassword)
    }
  } else if (field === 'confirmPassword') {
    errors.confirmPassword = validateConfirmPassword(form.confirmPassword)
  } else {
    errors.displayName = validateDisplayName(form.displayName)
  }
}

function validateAll(): boolean {
  validateField('userAccount')
  validateField('code')
  validateField('password')
  validateField('confirmPassword')
  validateField('displayName')

  const keys = Object.keys(errors) as Array<keyof typeof errors>
  const firstInvalid = keys.find((key) => errors[key])
  if (firstInvalid) {
    document.getElementById(fieldIds[firstInvalid])?.focus()
    return false
  }
  return true
}

function focusAlert() {
  nextTick(() => document.getElementById('register-alert')?.focus())
}

function startCountdown() {
  countdown.value = RESEND_SECONDS
  resendReadyNotice.value = false
  window.clearInterval(countdownTimer)
  countdownTimer = window.setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      window.clearInterval(countdownTimer)
      countdownTimer = undefined
      resendReadyNotice.value = true
    }
  }, 1000)
}

async function onSendCode() {
  if (sendingCode.value || countdown.value > 0) {
    return
  }
  // 先本地校验邮箱，省掉一次注定失败的请求
  const invalid = validateAccount(form.userAccount)
  if (invalid) {
    errors.userAccount = invalid
    document.getElementById('register-account')?.focus()
    return
  }

  sendingCode.value = true
  alert.value = ''
  try {
    await sendEmailCode(form.userAccount)
    startCountdown()
    document.getElementById('register-code')?.focus()
  } catch (error) {
    alert.value = error instanceof ApiError ? error.message : '验证码发送失败，请稍后重试'
    focusAlert()
  } finally {
    sendingCode.value = false
  }
}

onBeforeUnmount(() => window.clearInterval(countdownTimer))

async function onSubmit() {
  if (submitting.value) {
    return
  }
  alert.value = ''
  if (!validateAll()) {
    return
  }

  submitting.value = true
  try {
    await userStore.register({
      userAccount: form.userAccount,
      password: form.password,
      displayName: form.displayName,
      code: form.code,
    })
    // 邮箱只通过 sessionStorage 传递一次，不放 URL（会留在浏览器历史）
    sessionStorage.setItem('auth.pendingAccount', form.userAccount)
    await router.replace({ path: '/login', query: { registered: '1' } })
  } catch (error) {
    alert.value = error instanceof ApiError ? error.message : '注册失败，请稍后重试'
    focusAlert()
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthShell>
    <div class="auth-card">
      <p
        v-if="alert"
        id="register-alert"
        class="auth-alert auth-alert-danger"
        role="alert"
        tabindex="-1"
      >
        {{ alert }}
      </p>

      <!-- 倒计时归零时单次播报，不干扰日常读屏 -->
      <p v-if="resendReadyNotice" class="sr-only" role="status">
        可以重新发送验证码
      </p>

      <h1 class="auth-title">注册账号</h1>
      <p class="auth-subtitle">用邮箱接收验证码，密码只保存哈希</p>

      <form class="auth-form" novalidate @submit.prevent="onSubmit">
        <fieldset class="auth-fieldset" :disabled="submitting">
          <div class="form-fields">
            <!-- 登录邮箱 -->
            <AppField
              label="登录邮箱"
              for-id="register-account"
              required
              :error="errors.userAccount"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-account"
                  v-model="form.userAccount"
                  type="email"
                  autocomplete="username"
                  inputmode="email"
                  :maxlength="254"
                  placeholder="you@example.com"
                  :invalid="Boolean(errors.userAccount)"
                  :described-by="describedBy"
                  @blur="validateField('userAccount')"
                />
              </template>
            </AppField>

            <!-- 邮箱验证码 (输入框 + 获取验证码按钮底对齐) -->
            <AppField
              label="邮箱验证码"
              for-id="register-code"
              required
              :error="errors.code"
            >
              <template #default="{ describedBy }">
                <div class="code-input-row">
                  <AppInput
                    id="register-code"
                    v-model="form.code"
                    class="code-input"
                    inputmode="numeric"
                    :maxlength="6"
                    autocomplete="one-time-code"
                    placeholder="6 位数字"
                    :invalid="Boolean(errors.code)"
                    :described-by="describedBy"
                    @blur="validateField('code')"
                  />
                  <AppButton
                    type="button"
                    variant="secondary"
                    size="md"
                    class="code-btn"
                    :disabled="sendingCode || countdown > 0"
                    @click="onSendCode"
                  >
                    {{ codeButtonText }}
                  </AppButton>
                </div>
              </template>
            </AppField>

            <!-- 密码 -->
            <AppField
              label="密码"
              for-id="register-password"
              required
              :error="errors.password"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-password"
                  v-model="form.password"
                  type="password"
                  autocomplete="new-password"
                  placeholder="8-64 位，含字母和数字"
                  :invalid="Boolean(errors.password)"
                  :described-by="[describedBy, 'password-rules'].filter(Boolean).join(' ')"
                  @blur="validateField('password')"
                />
              </template>
            </AppField>

            <!-- 密码规则清单：文字 + 对勾/短横 + 状态文字 -->
            <ul id="password-rules" class="password-rules" aria-label="密码强度要求">
              <li
                v-for="rule in passwordRules"
                :key="rule.label"
                class="rule-item"
                :class="{ 'is-ok': rule.ok }"
              >
                <AppIcon :name="rule.ok ? 'check' : 'minus'" :size="14" class="rule-icon" />
                <span class="rule-label">{{ rule.label }}</span>
                <span class="rule-state">（{{ rule.ok ? '已满足' : '未满足' }}）</span>
              </li>
            </ul>

            <!-- 确认密码 -->
            <AppField
              label="确认密码"
              for-id="register-confirm"
              required
              :error="errors.confirmPassword"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-confirm"
                  v-model="form.confirmPassword"
                  type="password"
                  autocomplete="new-password"
                  placeholder="再输入一次密码"
                  :invalid="Boolean(errors.confirmPassword)"
                  :described-by="describedBy"
                  @blur="validateField('confirmPassword')"
                />
              </template>
            </AppField>

            <!-- 昵称（选填） -->
            <AppField
              label="昵称"
              for-id="register-name"
              optional
              :error="errors.displayName"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-name"
                  v-model="form.displayName"
                  autocomplete="nickname"
                  :maxlength="64"
                  placeholder="不填则展示邮箱"
                  :invalid="Boolean(errors.displayName)"
                  :described-by="describedBy"
                  @blur="validateField('displayName')"
                />
              </template>
            </AppField>
          </div>

          <div class="form-action">
            <AppButton
              type="submit"
              variant="primary"
              size="md"
              block
              :loading="submitting"
            >
              注册
            </AppButton>
          </div>
        </fieldset>
      </form>

      <p class="auth-foot-link">
        已有账号？<RouterLink to="/login" class="link">去登录</RouterLink>
      </p>
    </div>
  </AuthShell>
</template>

<style scoped>
.auth-card {
  width: 100%;
  max-width: 400px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 32px 28px;
}

.auth-alert {
  padding: 10px 14px;
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  margin-bottom: 20px;
}

.auth-alert-danger {
  background-color: var(--feedback-danger-bg);
  border: 1px solid var(--line);
  color: var(--feedback-danger);
}

.auth-title {
  font-size: var(--text-h2);
  line-height: var(--leading-h2);
  font-weight: 600;
  color: var(--ink-1);
}

.auth-subtitle {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  margin-top: 6px;
  margin-bottom: 24px;
}

.auth-fieldset {
  border: none;
  padding: 0;
  margin: 0;
}

.form-fields {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.code-input-row {
  display: flex;
  gap: 8px;
  align-items: stretch;
}

.code-input {
  flex: 1;
  min-width: 0;
}

.code-btn {
  flex-shrink: 0;
  min-width: 108px;
  white-space: nowrap;
}

/* 密码规则清单 */
.password-rules {
  list-style: none;
  padding: 0;
  margin: -4px 0 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rule-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
}

.rule-item.is-ok {
  color: var(--feedback-success);
  font-weight: 500;
}

.rule-icon {
  flex-shrink: 0;
}

.rule-state {
  font-size: var(--text-caption);
}

.form-action {
  margin-top: 24px;
}

.auth-foot-link {
  font-size: var(--text-ui);
  color: var(--ink-3);
  text-align: center;
  margin-top: 20px;
}

.auth-foot-link .link {
  color: var(--brand);
  font-weight: 500;
  text-decoration: none;
}
.auth-foot-link .link:hover {
  text-decoration: underline;
}
</style>
