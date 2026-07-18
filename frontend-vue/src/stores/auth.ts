import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../api/request'

export interface User {
  id: number
  email: string
  name: string
  role: string
  avatar?: string
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref<User | null>(null)
  const isLoggedIn = computed(() => !!token.value)

  async function login(email: string, password: string) {
    const res: any = await api.post('/auth/login', { email, password })
    token.value = res.data.token
    user.value = res.data.user
    localStorage.setItem('token', token.value)
    api.defaults.headers.Authorization = `Bearer ${token.value}`
    return res
  }

  async function register(data: any) {
    return api.post('/auth/register', data)
  }

  async function fetchMe() {
    if (!token.value) return
    api.defaults.headers.Authorization = `Bearer ${token.value}`
    try {
      const res: any = await api.get('/auth/me')
      user.value = res.data
    } catch {
      logout()
    }
  }

  async function changePassword(data: { oldPassword: string; newPassword: string; confirmPassword: string }) {
    return api.post('/auth/change-password', data)
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('remember_login')
    localStorage.removeItem('saved_email')
    delete api.defaults.headers.Authorization
  }

  return { token, user, isLoggedIn, login, register, fetchMe, changePassword, logout }
})
