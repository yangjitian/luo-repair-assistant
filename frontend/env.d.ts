/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** 后端基础地址；不配置时回退到 http://localhost:8081 */
  readonly VITE_API_BASE_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
