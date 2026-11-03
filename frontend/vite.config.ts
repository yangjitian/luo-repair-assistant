import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // 后端 CORS 白名单写的是 5171，端口被占用时必须直接报错，不能静默换端口（换了就连不上后端）
    port: 5171,
    strictPort: true,
  },
})
