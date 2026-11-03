import { ref } from 'vue'
import { defineStore } from 'pinia'

import * as authApi from '@/api/auth'
import { clearToken, getToken, setToken } from '@/api/request'
import type { LoginPayload, RegisterPayload, UserVO } from '@/api/types'

/**
 * 登录态仓库。
 *
 * 令牌同时存在于 localStorage（刷新后仍可用）与内存 ref（响应式）。
 * 用户信息不持久化：每次进首页都用 /me 重新拉，避免本地缓存与后端不一致。
 */
export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(getToken())
  const user = ref<UserVO | null>(null)

  async function login(payload: LoginPayload): Promise<UserVO> {
    const result = await authApi.login(payload)
    setToken(result.token)
    token.value = result.token
    user.value = result.user
    return result.user
  }

  async function register(payload: RegisterPayload): Promise<UserVO> {
    return authApi.register(payload)
  }

  async function fetchMe(): Promise<UserVO> {
    const me = await authApi.getMe()
    user.value = me
    return me
  }

  async function logout(): Promise<void> {
    try {
      await authApi.logout()
    } catch {
      // 令牌已失效时后端同样返回 401，此时本地状态仍必须清干净
    }
    reset()
  }

  function reset(): void {
    token.value = null
    user.value = null
    clearToken()
  }

  return { token, user, login, register, fetchMe, logout, reset }
})
