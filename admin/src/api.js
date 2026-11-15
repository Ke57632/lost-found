import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body.code !== 'undefined') {
      if (body.code !== 200) {
        ElMessage.error(body.message || '请求失败')
        return Promise.reject(new Error(body.message || '请求失败'))
      }
      return body.data
    }
    return body
  },
  (err) => {
    ElMessage.error('网络异常，请确认后端已启动')
    return Promise.reject(err)
  }
)

export const api = {
  // 大屏 / 概览
  overview: () => http.get('/dashboard/overview'),
  trend: (days = 7) => http.get('/dashboard/trend', { params: { days } }),
  category: () => http.get('/dashboard/category'),
  location: (limit = 5) => http.get('/dashboard/location', { params: { limit } }),
  recent: (limit = 10) => http.get('/dashboard/recent', { params: { limit } }),

  // 失物
  lostList: (params) => http.get('/admin/lost', { params }),
  deleteLost: (id) => http.delete(`/admin/lost/${id}`),
  updateLostStatus: (id, status) => http.put(`/item/lost/${id}/status`, { status }),

  // 拾物
  foundList: (params) => http.get('/admin/found', { params }),
  deleteFound: (id) => http.delete(`/admin/found/${id}`),
  updateFoundStatus: (id, status) => http.put(`/item/found/${id}/status`, { status }),

  // 匹配记录
  matchList: (params) => http.get('/admin/match', { params }),
  updateMatchStatus: (id, status) => http.put(`/admin/match/${id}/status`, { status }),

  // 用户
  userList: (params) => http.get('/admin/user', { params })
}
