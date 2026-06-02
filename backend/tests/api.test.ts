import { describe, it, expect, beforeAll } from 'vitest'

const BASE = 'http://localhost:3001/api'

describe('API Integration', () => {
  let token: string

  beforeAll(async () => {
    const res = await fetch(`${BASE}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'admin@company.com', password: '123456' }),
    })
    const data = await res.json()
    token = data.data.token
  })

  it('should login successfully', () => {
    expect(token).toBeDefined()
    expect(typeof token).toBe('string')
  })

  it('should get current user', async () => {
    const res = await fetch(`${BASE}/auth/me`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    const data = await res.json()
    expect(data.success).toBe(true)
    expect(data.data.email).toBe('admin@company.com')
    expect(data.data.role).toBe('ADMIN')
  })

  it('should get employees list', async () => {
    const res = await fetch(`${BASE}/employees`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    const data = await res.json()
    expect(data.success).toBe(true)
    expect(Array.isArray(data.data.list)).toBe(true)
  })

  it('should get departments', async () => {
    const res = await fetch(`${BASE}/departments`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    const data = await res.json()
    expect(data.success).toBe(true)
    expect(Array.isArray(data.data)).toBe(true)
  })

  it('should get performance cycles', async () => {
    const res = await fetch(`${BASE}/cycles`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    const data = await res.json()
    expect(data.success).toBe(true)
    expect(Array.isArray(data.data)).toBe(true)
  })

  it('should get dashboard stats', async () => {
    const res = await fetch(`${BASE}/dashboard/stats`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    const data = await res.json()
    expect(data.success).toBe(true)
    expect(typeof data.data.totalEmployees).toBe('number')
  })
})
