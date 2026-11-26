<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ApiError } from '@/api/request'
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AuthShell from '@/components/auth/AuthShell.vue'
import { useUserStore } from '@/stores/user'

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const form = reactive({ userAccount: '', password: '' })
const errors = reactive({ userAccount: '', password: '' })
const submitting = ref(false)
const alert = ref<{ tone: 'danger' | 'success'; message: string } | null>(null)

const justRegistered = computed(() => route.query.registered === '1')

const fieldIds: Record<keyof typeof errors, string> = {
  userAccount: 'login-account',
  password: 'login-password',
}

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
  return value ? '' : '请输入密码'
}

function validateField(field: keyof typeof errors) {
  errors[field] =
    field === 'userAccount' ? validateAccount(form[field]) : validatePassword(form[field])
}

function validateAll(): boolean {
  validateField('userAccount')
  validateField('password')
  const keys = Object.keys(errors) as Array<keyof typeof errors>
  const firstInvalid = keys.find((key) => errors[key])
  if (firstInvalid) {
    document.getElementById(fieldIds[firstInvalid])?.focus()
    return false
  }
  return true
}

function focusAlert() {
  nextTick(() => document.getElementById('login-alert')?.focus())
}

function safeRedirect(raw: unknown): string | null {
  if (typeof raw !== 'string') return null
  if (!raw.startsWith('/') || raw.startsWith('//')) return null
  return raw
}

async function onSubmit() {
  if (submitting.value) {
    return
  }
  alert.value = null
  if (!validateAll()) {
    return
  }

  submitting.value = true
  try {
    await userStore.login({ userAccount: form.userAccount, password: form.password })
    const target =
      safeRedirect(route.query.redirect) ??
      (userStore.user?.role === 'ADMIN' ? '/admin/dashboard' : '/assets')
    await router.replace(target)
  } catch (error) {
    alert.value = {
      tone: 'danger',
      message: error instanceof ApiError ? error.message : '登录失败，请稍后重试',
    }
    focusAlert()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  const pending = sessionStorage.getItem('auth.pendingAccount')
  if (!pending) {
    nextTick(() => document.getElementById('login-account')?.focus())
    return
  }
  sessionStorage.removeItem('auth.pendingAccount')
  form.userAccount = pending
  nextTick(() => document.getElementById('login-password')?.focus())
})
</script>

<template>
  <AuthShell>
    <div class="auth-card">
      <p
        v-if="alert"
        id="login-alert"
        class="auth-alert"
        :class="`auth-alert-${alert.tone}`"
        role="alert"
        tabindex="-1"
      >
        {{ alert.message }}
      </p>
      <p
        v-else-if="justRegistered"
        id="login-registered-status"
        class="auth-alert auth-alert-success"
        role="status"
      >
        注册成功，请使用刚才的邮箱登录
      </p>

      <div class="auth-header">
        <h1 class="auth-title">登录工作台</h1>
        <p class="auth-subtitle">使用注册邮箱进入你的设备档案与核验记录</p>
      </div>

      <form class="auth-form" novalidate @submit.prevent="onSubmit">
        <fieldset class="auth-fieldset" :disabled="submitting">
          <div class="form-fields">
            <AppField
              label="登录邮箱"
              for-id="login-account"
              required
              hide-required-mark
              :error="errors.userAccount"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="login-account"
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
              label="登录密码"
              for-id="login-password"
              required
              hide-required-mark
              :error="errors.password"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="login-password"
                  v-model="form.password"
                  size="lg"
                  type="password"
                  password-toggle
                  autocomplete="current-password"
                  placeholder="请输入密码"
                  :invalid="Boolean(errors.password)"
                  :described-by="describedBy"
                  @blur="validateField('password')"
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
              登录
            </AppButton>
          </div>
        </fieldset>
      </form>

      <p class="auth-foot-link">
        还没有账号？<RouterLink to="/register" class="link">创建一个账号</RouterLink>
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
  margin-bottom: 18px;
}

.auth-alert-danger {
  background-color: var(--c-danger-soft);
  border: 1px solid #ebd0cc;
  color: var(--c-danger-ink);
}

.auth-alert-success {
  background-color: var(--c-success-soft);
  border: 1px solid #cfe2d5;
  color: var(--c-success-ink);
}

.auth-header {
  margin-bottom: 24px;
}

.auth-title {
  font-family: var(--f-serif);
  font-size: 28px;
  line-height: 1.28;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--c-ink);
}

.auth-subtitle {
  font-size: var(--t-ui);
  line-height: 1.65;
  color: var(--c-ink-3);
  margin-top: 6px;
}

.auth-fieldset {
  border: none;
  padding: 0;
  margin: 0;
}

.form-fields {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.form-action {
  margin-top: 26px;
}

.auth-foot-link {
  font-size: var(--t-ui);
  color: var(--c-ink-3);
  text-align: center;
  margin-top: 20px;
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
