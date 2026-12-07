/**
 * uni-app 请求封装
 * 后端统一返回 { code, message, data }
 */
function resolveBaseUrl() {
  // #ifdef H5
  const envBase = import.meta.env && import.meta.env.VITE_API_BASE
  if (envBase) return envBase
  // 开发环境由 Vite 代理 /api、/files、/demo 到 8080；
  // 生产环境由 Nginx 反向代理，前端统一使用相对路径，避免写死 IP 和端口。
  return ''
  // #endif
  return 'http://localhost:8080'
}

export const BASE_URL = resolveBaseUrl()

function buildQuery(data) {
  if (!data) return ''
  const parts = []
  Object.keys(data).forEach((key) => {
    const value = data[key]
    if (value === undefined || value === null || value === '') return
    parts.push(encodeURIComponent(key) + '=' + encodeURIComponent(value))
  })
  return parts.length ? '?' + parts.join('&') : ''
}

export function request(options) {
  const method = (options.method || 'GET').toUpperCase()
  let url = BASE_URL + options.url

  if (method === 'GET') {
    url += buildQuery(options.data)
  }

  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('lf_token')
    const header = { 'Content-Type': 'application/json' }
    if (token) header.Authorization = 'Bearer ' + token

    uni.request({
      url,
      method,
      data: method === 'GET' ? undefined : options.data,
      header,
      timeout: options.timeout || 15000,
      success(res) {
        const body = res.data
        if (body && typeof body.code !== 'undefined') {
          if (body.code === 200) {
            resolve(body.data)
          } else {
            const msg = body.message || '请求失败'
            if (body.code === 401) {
              uni.removeStorageSync('lf_token')
              uni.removeStorageSync('lf_user')
            }
            if (options.silent !== true) uni.showToast({ title: msg, icon: 'none' })
            reject(new Error(msg))
          }
          return
        }
        resolve(body)
      },
      fail(err) {
        if (options.silent !== true) {
          uni.showToast({ title: '网络异常，请确认后端已启动', icon: 'none' })
        }
        reject(err)
      }
    })
  })
}

export const api = {
  // 账号
  login: (data) => request({ url: '/api/user/login', method: 'POST', data }),
  register: (data) => request({ url: '/api/user/register', method: 'POST', data }),
  me: () => request({ url: '/api/user/me' }),
  logout: () => request({ url: '/api/user/logout', method: 'POST' }),

  // 大屏 / 概览
  overview: () => request({ url: '/api/dashboard/overview' }),
  trend: (days = 7) => request({ url: '/api/dashboard/trend', data: { days } }),
  category: () => request({ url: '/api/dashboard/category' }),
  location: (limit = 5) => request({ url: '/api/dashboard/location', data: { limit } }),
  recent: (limit = 10) => request({ url: '/api/dashboard/recent', data: { limit } }),

  // 发布 / 我的发布（学生端）
  publishLost: (data) => request({ url: '/api/item/lost', method: 'POST', data }),
  publishFound: (data) => request({ url: '/api/item/found', method: 'POST', data }),
  myLost: (userId) => request({ url: '/api/item/my/lost', data: { userId } }),
  myFound: (userId) => request({ url: '/api/item/my/found', data: { userId } }),
  lostDetail: (id) => request({ url: '/api/item/lost/' + id }),
  foundDetail: (id) => request({ url: '/api/item/found/' + id }),

  // 首页公开列表（只看待处理记录）
  publicLost: (params) => request({ url: '/api/item/lost', data: params || {} }),
  publicFound: (params) => request({ url: '/api/item/found', data: params || {} }),

  // 单条匹配查询（发布后轮询用）
  matchByLost: (id) => request({ url: '/api/match/lost/' + id }),
  matchByFound: (id) => request({ url: '/api/match/found/' + id }),

  // 首页 AI 找物（自然语言）
  aiSearch: (data) => request({ url: '/api/ai/search', method: 'POST', data, timeout: 40000 }),

  // 失物
  lostList: (params) => request({ url: '/api/admin/lost', data: params }),
  deleteLost: (id) => request({ url: '/api/admin/lost/' + id, method: 'DELETE' }),
  updateLostStatus: (id, status) =>
    request({ url: '/api/item/lost/' + id + '/status', method: 'PUT', data: { status } }),

  // 拾物
  foundList: (params) => request({ url: '/api/admin/found', data: params }),
  deleteFound: (id) => request({ url: '/api/admin/found/' + id, method: 'DELETE' }),
  updateFoundStatus: (id, status) =>
    request({ url: '/api/item/found/' + id + '/status', method: 'PUT', data: { status } }),

  // 匹配记录
  matchList: (params) => request({ url: '/api/admin/match', data: params }),
  updateMatchStatus: (id, status) =>
    request({ url: '/api/admin/match/' + id + '/status', method: 'PUT', data: { status } }),

  // 认领（学生端）
  applyClaim: (data) => request({ url: '/api/claim/apply', method: 'POST', data }),
  myClaims: (userId) => request({ url: '/api/claim/my', data: { userId } }),
  auditClaim: (id, data) => request({ url: '/api/claim/' + id + '/audit', method: 'PUT', data }),
  verifyClaim: (id, data) => request({ url: '/api/claim/' + id + '/verify', method: 'PUT', data }),

  // 认领（后台）
  adminClaims: (params) => request({ url: '/api/admin/claim', data: params }),
  adminAuditClaim: (id, data) =>
    request({ url: '/api/admin/claim/' + id + '/audit', method: 'PUT', data }),
  adminVerifyClaim: (id, data) =>
    request({ url: '/api/admin/claim/' + id + '/verify', method: 'PUT', data }),

  // 站内消息
  notifications: (userId, params) =>
    request({ url: '/api/notification', data: { userId, ...(params || {}) } }),
  unreadCount: (userId, silent = false) =>
    request({ url: '/api/notification/unread', data: { userId }, silent }),
  readNotification: (id, userId) =>
    request({ url: '/api/notification/' + id + '/read?userId=' + encodeURIComponent(userId), method: 'PUT' }),
  readAllNotifications: (userId) =>
    request({ url: '/api/notification/read-all?userId=' + encodeURIComponent(userId), method: 'PUT' }),

  // 用户
  userList: (params) => request({ url: '/api/admin/user', data: params }),
  createUser: (data) => request({ url: '/api/admin/user', method: 'POST', data }),
  deleteUser: (id) => request({ url: '/api/admin/user/' + id, method: 'DELETE' })
}

/** 登录态（本地存储） */
export const auth = {
  get token() {
    return uni.getStorageSync('lf_token') || ''
  },
  get user() {
    try {
      return JSON.parse(uni.getStorageSync('lf_user') || 'null')
    } catch (e) {
      return null
    }
  },
  isAdmin() {
    const u = this.user
    return !!u && u.role === 1
  },
  homePage() {
    return this.isAdmin() ? '/pages/admin/admin' : '/pages/home/home'
  },
  login(token, user) {
    uni.setStorageSync('lf_token', token)
    uni.setStorageSync('lf_user', JSON.stringify(user || null))
    uni.removeStorageSync('lf_admin_token')
  },
  setUser(user) {
    uni.setStorageSync('lf_user', JSON.stringify(user || null))
  },
  logout() {
    uni.removeStorageSync('lf_token')
    uni.removeStorageSync('lf_user')
    uni.removeStorageSync('lf_admin_token')
  }
}
