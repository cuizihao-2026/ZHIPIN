// 自动判断环境：本地开发走 Vite 代理（同源请求，Cookie 正常工作），生产用服务器地址
const isLocal = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1'
export const API_BASE_URL = isLocal ? '' : 'https://zhipin.toptop.me'

export const config = {
  apiBaseUrl: API_BASE_URL,
  timeout: 30000
}

export default config
