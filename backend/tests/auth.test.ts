import { describe, it, expect } from 'vitest'
import bcrypt from 'bcryptjs'
import { generateToken, verifyToken } from '../src/utils/jwt'

describe('JWT utils', () => {
  it('should generate and verify token', () => {
    const payload = { userId: 1, email: 'test@test.com', role: 'ADMIN' }
    const token = generateToken(payload)
    expect(typeof token).toBe('string')

    const decoded = verifyToken(token)
    expect(decoded.userId).toBe(1)
    expect(decoded.email).toBe('test@test.com')
    expect(decoded.role).toBe('ADMIN')
  })
})

describe('bcrypt', () => {
  it('should hash and compare password', async () => {
    const password = '123456'
    const hashed = await bcrypt.hash(password, 10)
    const valid = await bcrypt.compare(password, hashed)
    expect(valid).toBe(true)

    const invalid = await bcrypt.compare('wrong', hashed)
    expect(invalid).toBe(false)
  })
})
