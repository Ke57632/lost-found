/**
 * uni-app 请求封装
 * 后端统一返回 { code, message, data }
 */
export const BASE_URL = 'http://localhost:8080'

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
    uni.request({
      url,
      method,
      data: method === 'GET' ? undefined : options.data,
      header: { 'Content-Type': 'application/json' },
      timeout: options.timeout || 15000,
      success(res) {
        const body = res.data
        if (body && typeof body.code !== 'undefined') {
          if (body.code === 200) {
            resolve(body.data)
          } else {
            const msg = body.message || '请求失败'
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
  // 大屏 / 概览
  overview: () => request({ url: '/api/dashboard/overview' }),
  trend: (days = 7) => request({ url: '/api/dashboard/trend', data: { days } }),
  category: () => request({ url: '/api/dashboard/category' }),
  location: (limit = 5) => request({ url: '/api/dashboard/location', data: { limit } }),
  recent: (limit = 10) => request({ url: '/api/dashboard/recent', data: { limit } }),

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

  // 用户
  userList: (params) => request({ url: '/api/admin/user', data: params })
}

/** 登录态（本地存储） */
export const auth = {
  get token() {
    return uni.getStorageSync('lf_admin_token') || ''
  },
  login() {
    uni.setStorageSync('lf_admin_token', String(Date.now()))
  },
  logout() {
    uni.removeStorageSync('lf_admin_token')
  }
}
