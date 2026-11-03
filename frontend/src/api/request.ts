import type { BaseResponse } from './types'

/**
 * 后端基础地址。不配置 VITE_API_BASE_URL 时指向本地后端（端口 8081）。
 * 不使用 Vite 代理：跨域由后端 CorsConfig 处理，前端直连，部署形态变化时只改这一个变量。
 */
const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8081'

const TOKEN_KEY = 'luo-repair-token'

/** 登录页 / 注册页：这两个页面上收到 401 不应再跳转，否则会自己跳自己 */
const AUTH_PAGES = ['/login', '/register']

export class ApiError extends Error {
  readonly code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

export function isLoggedIn(): boolean {
  return Boolean(getToken())
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  /** 是否附带 Bearer 令牌，默认附带 */
  auth?: boolean
}

/**
 * 统一请求入口：附带令牌、解析 BaseResponse、把非 200 业务码转成异常。
 *
 * 401 的处理分两种：请求本身带了令牌说明会话失效，清掉本地令牌并跳登录页；
 * 没带令牌（例如登录口令错误）则原样抛出，让页面把错误文案显示在表单上。
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, auth = true } = options
  const headers = new Headers({ Accept: 'application/json' })
  if (body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }
  const token = getToken()
  if (auth && token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })

  let payload: BaseResponse<T> | null = null
  try {
    payload = (await response.json()) as BaseResponse<T>
  } catch {
    // 204 或非 JSON 响应，保持 payload 为 null，由下面的分支统一处理
  }

  if (response.status === 401) {
    // 只有「带令牌的请求被拒」才说明会话失效；登录接口本身也返回 401（口令错误），
    // 那种情况下清令牌会把已登录用户在 /login 上悄悄踢掉
    if (auth) {
      clearToken()
      if (!AUTH_PAGES.includes(window.location.pathname)) {
        const redirect = encodeURIComponent(window.location.pathname + window.location.search)
        window.location.replace(`/login?redirect=${redirect}`)
      }
    }
    throw new ApiError(payload?.code ?? 401, payload?.message ?? '登录状态已失效，请重新登录')
  }

  if (!response.ok || payload === null || payload.code !== 200) {
    throw new ApiError(payload?.code ?? response.status, payload?.message ?? '请求失败，请稍后重试')
  }

  return payload.data
}
