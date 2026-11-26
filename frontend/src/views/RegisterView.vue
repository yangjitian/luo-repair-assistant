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

      <p v-if="resendReadyNotice" class="sr-only" role="status">
        可以重新发送验证码
      </p>

      <div class="auth-header">
        <h1 class="auth-title">创建账号</h1>
        <p class="auth-subtitle">使用邮箱验证码完成注册，建立你的个人设备档案</p>
      </div>

      <form class="auth-form" novalidate @submit.prevent="onSubmit">
        <fieldset class="auth-fieldset" :disabled="submitting">
          <div class="form-fields">
            <AppField
              label="登录邮箱"
              for-id="register-account"
              required
              hide-required-mark
              :error="errors.userAccount"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-account"
                  v-model="form.userAccount"
                  size="lg"
                  type="email"
                  autocomplete="username"
                  inputmode="email"
                  :maxlength="254"
                  placeholder="name@example.com"
                  :invalid="Boolean(errors.userAccount)"
                  :described-by="describedBy"
                  @blur="validateField('userAccount')"
                />
              </template>
            </AppField>

            <AppField
              label="邮箱验证码"
              for-id="register-code"
              required
              hide-required-mark
              :error="errors.code"
            >
              <template #default="{ describedBy }">
                <div class="code-input-row">
                  <AppInput
                    id="register-code"
                    v-model="form.code"
                    size="lg"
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

            <AppField
              label="设置密码"
              for-id="register-password"
              required
              hide-required-mark
              :error="errors.password"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-password"
                  v-model="form.password"
                  size="lg"
                  type="password"
                  password-toggle
                  autocomplete="new-password"
                  placeholder="8-64 位，含字母和数字"
                  :invalid="Boolean(errors.password)"
                  :described-by="[describedBy, 'password-rules'].filter(Boolean).join(' ')"
                  @blur="validateField('password')"
                />
              </template>
            </AppField>

            <ul id="password-rules" class="password-rules" aria-label="密码强度要求">
              <li
                v-for="rule in passwordRules"
                :key="rule.label"
                class="rule-chip"
                :class="{ 'is-ok': rule.ok }"
              >
                <AppIcon :name="rule.ok ? 'check' : 'minus'" :size="12" class="rule-icon" />
                <span>{{ rule.label }}</span>
              </li>
            </ul>

            <AppField
              label="确认密码"
              for-id="register-confirm"
              required
              hide-required-mark
              :error="errors.confirmPassword"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="register-confirm"
                  v-model="form.confirmPassword"
                  size="lg"
                  type="password"
                  password-toggle
                  autocomplete="new-password"
                  placeholder="再次输入密码"
                  :invalid="Boolean(errors.confirmPassword)"
                  :described-by="describedBy"
                  @blur="validateField('confirmPassword')"
                />
              </template>
            </AppField>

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
                  size="lg"
                  autocomplete="nickname"
                  :maxlength="64"
                  placeholder="不填则默认展示邮箱"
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
              size="lg"
              shape="pill"
              block
              :loading="submitting"
            >
              完成注册
            </AppButton>
          </div>
        </fieldset>
      </form>

      <p class="auth-foot-link">
        已有账号？<RouterLink to="/login" class="link">立即登录</RouterLink>
      </p>
    </div>
  </AuthShell>
</template>

<style scoped>
.auth-card {
  width: 100%;
}

.auth-alert {
  padding: 10px 12px;
  border-radius: 9px;
  font-size: var(--t-sm);
  line-height: 1.6;
  margin-bottom: 16px;
}

.auth-alert-danger {
  background-color: var(--c-danger-soft);
  border: 1px solid #ebd0cc;
  color: var(--c-danger-ink);
}

.auth-header {
  margin-bottom: 20px;
}

.auth-title {
  font-family: var(--f-serif);
  font-size: 27px;
  line-height: 1.28;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--c-ink);
}

.auth-subtitle {
  font-size: var(--t-ui);
  line-height: 1.6;
  color: var(--c-ink-3);
  margin-top: 5px;
}

.auth-fieldset {
  border: none;
  padding: 0;
  margin: 0;
}

.form-fields {
  display: flex;
  flex-direction: column;
  gap: 14px;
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
  height: 42px;
  min-width: 112px;
  border-radius: 9px;
  white-space: nowrap;
}

/* 紧凑单行密码校验标签组 */
.password-rules {
  list-style: none;
  padding: 0;
  margin: -4px 0 0;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.rule-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11.5px;
  line-height: 1;
  padding: 5px 9px;
  border-radius: var(--r-pill);
  color: var(--c-ink-3);
  background: var(--c-surface-2);
  border: 1px solid var(--c-line);
  transition:
    color var(--e-fast) var(--e-ease),
    background-color var(--e-fast) var(--e-ease),
    border-color var(--e-fast) var(--e-ease);
}

.rule-chip.is-ok {
  color: var(--c-success-ink);
  background: var(--c-success-soft);
  border-color: #cfe2d5;
  font-weight: 600;
}

.rule-icon {
  flex-shrink: 0;
}

.form-action {
  margin-top: 22px;
}

.auth-foot-link {
  font-size: var(--t-ui);
  color: var(--c-ink-3);
  text-align: center;
  margin-top: 18px;
}

.auth-foot-link .link {
  color: var(--c-primary);
  font-weight: 600;
  text-decoration: none;
}

.auth-foot-link .link:hover {
  color: var(--c-primary-hover);
  text-decoration: underline;
}
</style>
