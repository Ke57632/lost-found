import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// 启动后打印所有页面地址，方便在 HBuilderX / 终端里直接点链接
const PAGES = [
  ['首页', '/#/pages/home/home'],
  ['数据大屏', '/#/pages/dashboard/dashboard'],
  ['学生发布', '/#/pages/publish/publish'],
  ['个人中心', '/#/pages/my/my'],
  ['后台登录', '/#/pages/login/login'],
  ['后台管理', '/#/pages/admin/admin']
]

function printPagesPlugin() {
  return {
    name: 'lf-print-pages',
    apply: 'serve',
    configureServer(server) {
      server.httpServer && server.httpServer.once('listening', () => {
        const addr = server.httpServer.address()
        const port = (addr && typeof addr === 'object' && addr.port) || 5175
        const host = server.config.server.host
        const hostname = !host || host === '0.0.0.0' || host === '::' ? 'localhost' : host
        const base = `http://${hostname}:${port}`

        const line = '  ' + '-'.repeat(64)
        const rows = PAGES.map(([name, path]) => {
          const pad = name.length < 4 ? '　' : ''
          return `  |  ${name}${pad}  ${base}${path}`
        })

        console.log(
          [
            '',
            line,
            '  |  校园失物招领智能匹配系统 · 前端启动成功',
            '  |  后端接口  http://localhost:8080',
            line,
            ...rows,
            line,
            ''
          ].join('\n')
        )
      })
    }
  }
}

export default defineConfig({
  plugins: [uni(), printPagesPlugin()],
  server: {
    host: '0.0.0.0',
    port: 5175,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/files': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/demo': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  }
})
