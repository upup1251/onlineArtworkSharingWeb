import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) return

          if (id.includes('@element-plus/icons-vue')) {
            return 'vendor-element-icons'
          }
          if (id.includes('element-plus')) {
            if (
              id.includes('/date-picker') ||
              id.includes('/time-picker') ||
              id.includes('/calendar')
            ) {
              return 'vendor-element-date'
            }
            return 'vendor-element'
          }
          if (id.includes('@yeger/vue-masonry-wall')) {
            return 'vendor-masonry'
          }
          if (id.includes('vuedraggable')) {
            return 'vendor-drag'
          }
          if (id.includes('axios')) {
            return 'vendor-axios'
          }
          if (id.includes('dayjs')) {
            return 'vendor-dayjs'
          }
          if (id.includes('lodash') || id.includes('lodash-es') || id.includes('lodash-unified')) {
            return 'vendor-lodash'
          }
          if (id.includes('@floating-ui')) {
            return 'vendor-floating'
          }
          if (id.includes('async-validator')) {
            return 'vendor-validator'
          }
          if (id.includes('vue-router')) {
            return 'vendor-router'
          }
          if (id.includes('/vue/')) {
            return 'vendor-vue'
          }
          return 'vendor-misc'
        }
      }
    }
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
})
