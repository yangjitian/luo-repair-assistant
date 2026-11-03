import { request } from './request'
import type { LoginPayload, LoginVO, RegisterPayload, UserVO } from './types'

/**
 * 认证接口，路径与后端 AuthController 的 /api/v1/auth 保持一致。
 */
export function sendEmailCode(userAccount: string): Promise<void> {
  return request<void>('/api/v1/auth/email-code', {
    method: 'POST',
    body: { userAccount },
    auth: false,
  })
}

export function register(payload: RegisterPayload): Promise<UserVO> {
  return request<UserVO>('/api/v1/auth/register', { method: 'POST', body: payload, auth: false })
}

export function login(payload: LoginPayload): Promise<LoginVO> {
  return request<LoginVO>('/api/v1/auth/login', { method: 'POST', body: payload, auth: false })
}

export function logout(): Promise<void> {
  return request<void>('/api/v1/auth/logout', { method: 'POST' })
}

export function getMe(): Promise<UserVO> {
  return request<UserVO>('/api/v1/auth/me')
}
