import axios from 'axios'

export const http = axios.create({
  baseURL: (window as any).env?.API_BASE_URL ?? import.meta.env.VITE_API_BASE_URL ?? '/api-manager',
  timeout: 20000
})

http.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload && typeof payload === 'object' && 'code' in payload && 'data' in payload) {
      if (payload.code === 0) {
        response.data = payload.data
        return response
      }
      return Promise.reject(new Error(payload.message ?? '请求失败'))
    }
    return response
  },
  (error) => {
    return Promise.reject(error)
  }
)
