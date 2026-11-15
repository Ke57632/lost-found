import axios from 'axios'

const http = axios.create({
  baseURL: 'http://localhost:8080',
  timeout: 10000
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body.code !== 'undefined') {
      if (body.code !== 200) {
        return Promise.reject(new Error(body.message || '请求失败'))
      }
      return body.data
    }
    return body
  },
  (err) => Promise.reject(err)
)

export const api = {
  overview: () => http.get('/api/dashboard/overview'),
  trend: (days = 7) => http.get('/api/dashboard/trend', { params: { days } }),
  category: () => http.get('/api/dashboard/category'),
  location: (limit = 5) => http.get('/api/dashboard/location', { params: { limit } }),
  recent: (limit = 10) => http.get('/api/dashboard/recent', { params: { limit } })
}
