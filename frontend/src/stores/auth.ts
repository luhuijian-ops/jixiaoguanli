import { create } from 'zustand'
import { User } from '../types'
import { authApi } from '../services/api'

interface AuthState {
  user: User | null
  token: string | null
  isLoading: boolean
  login: (email: string, password: string) => Promise<void>
  logout: () => void
  fetchMe: () => Promise<void>
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  token: localStorage.getItem('token'),
  isLoading: false,
  login: async (email, password) => {
    const res: any = await authApi.login({ email, password })
    localStorage.setItem('token', res.data.token)
    set({ user: res.data.user, token: res.data.token })
  },
  logout: () => {
    localStorage.removeItem('token')
    set({ user: null, token: null })
  },
  fetchMe: async () => {
    const token = localStorage.getItem('token')
    if (!token) return
    try {
      const res: any = await authApi.me()
      set({ user: res.data })
    } catch {
      localStorage.removeItem('token')
      set({ user: null, token: null })
    }
  },
}))
