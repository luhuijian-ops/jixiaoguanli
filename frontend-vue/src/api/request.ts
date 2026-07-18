import axios from 'axios'
import { ElMessage } from 'element-plus'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (res) => res.data,
  (err: any) => {
    const data = err.response?.data
    const status = err.response?.status
    const msg =
      data?.error ||
      data?.message ||
      (!err.response ? '网络异常，请检查服务是否运行' : '请求失败')

    if (status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(err)
  }
)

export function downloadBlob(url: string, params?: any, filename?: string) {
  return api.get(url, { params, responseType: 'blob' }).then((data: any) => {
    const blob = data instanceof Blob ? data : new Blob([data])
    const blobUrl = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = blobUrl
    link.setAttribute('download', filename || 'download.xlsx')
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    setTimeout(() => window.URL.revokeObjectURL(blobUrl), 1000)
  }).catch(() => {
    // 错误已由 api 响应拦截器统一提示
  })
}

export default api
