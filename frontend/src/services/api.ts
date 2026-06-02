import axios, { AxiosError } from 'axios'
import { message } from 'antd'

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
  (err: AxiosError<{ error?: string; message?: string }>) => {
    const msg = err.response?.data?.error || err.response?.data?.message || '请求失败'
    if (err.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    } else {
      message.error(msg)
    }
    return Promise.reject(err)
  }
)

export default api

export const authApi = {
  login: (data: { email: string; password: string }) => api.post('/auth/login', data),
  register: (data: { email: string; password: string; name: string; role?: string }) => api.post('/auth/register', data),
  me: () => api.get('/auth/me'),
}

export const employeeApi = {
  list: (params?: Record<string, string>) => api.get('/employees', { params }),
  get: (id: number) => api.get(`/employees/${id}`),
  create: (data: any) => api.post('/employees', data),
  update: (id: number, data: any) => api.put(`/employees/${id}`, data),
  remove: (id: number) => api.delete(`/employees/${id}`),
}

export const deptApi = {
  list: () => api.get('/departments'),
  create: (data: any) => api.post('/departments', data),
  update: (id: number, data: any) => api.put(`/departments/${id}`, data),
  remove: (id: number) => api.delete(`/departments/${id}`),
}

export const cycleApi = {
  list: () => api.get('/cycles'),
  get: (id: number) => api.get(`/cycles/${id}`),
  create: (data: any) => api.post('/cycles', data),
  update: (id: number, data: any) => api.put(`/cycles/${id}`, data),
  updateStatus: (id: number, status: string) => api.patch(`/cycles/${id}/status`, { status }),
}

export const goalApi = {
  list: (params?: Record<string, string>) => api.get('/goals', { params }),
  create: (data: any) => api.post('/goals', data),
  update: (id: number, data: any) => api.put(`/goals/${id}`, data),
}

export const evalApi = {
  list: (params?: Record<string, string>) => api.get('/evaluations', { params }),
  create: (data: any) => api.post('/evaluations', data),
}

export const resultApi = {
  list: (params?: Record<string, string>) => api.get('/results', { params }),
}

export const dashboardApi = {
  stats: () => api.get('/dashboard/stats'),
  deptStats: (cycleId?: number) => api.get('/dashboard/departments', { params: cycleId ? { cycleId } : undefined }),
  grades: (cycleId?: number) => api.get('/dashboard/grades', { params: cycleId ? { cycleId } : undefined }),
  activities: () => api.get('/dashboard/activities'),
}
