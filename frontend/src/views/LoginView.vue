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

/** 从注册页跳回来时带 registered=1，用于提示注册成功 */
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
  if (!raw.startsWith('/') || raw.startsWith('//')) return null // 挡掉 //evil.com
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
      (userStore.user?.role === 'ADMIN' ? '/admin/rules' : '/assets')
    await router.replace(target)
  } catch (error) {
    // 后端文案原样展示；输入框内容不清空，页面不跳转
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
    // 无预填时，聚焦邮箱
    nextTick(() => document.getElementById('login-account')?.focus())
    return
  }
  // 读到即删：邮箱只用来预填一次，不留在存储里，也不放进 URL（会进浏览器历史）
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

      <h1 class="auth-title">登录</h1>
      <p class="auth-subtitle">进入你的设备档案，继续上一次的核验</p>

      <form class="auth-form" novalidate @submit.prevent="onSubmit">
        <fieldset class="auth-fieldset" :disabled="submitting">
          <div class="form-fields">
            <AppField
              label="登录邮箱"
              for-id="login-account"
              required
              :error="errors.userAccount"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="login-account"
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

            <AppField
              label="密码"
              for-id="login-password"
              required
              :error="errors.password"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="login-password"
                  v-model="form.password"
                  type="password"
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
              size="md"
              block
              :loading="submitting"
            >
              登录
            </AppButton>
          </div>
        </fieldset>
      </form>

      <p class="auth-foot-link">
        还没有账号？<RouterLink to="/register" class="link">创建一个</RouterLink>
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

.auth-alert-success {
  background-color: var(--feedback-success-bg);
  border: 1px solid var(--line);
  color: var(--feedback-success);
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
