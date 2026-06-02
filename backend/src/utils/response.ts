import { Response } from 'express'

export interface ApiResponse<T = unknown> {
  success: boolean
  data?: T
  message?: string
  error?: string
}

export function success<T>(res: Response, data: T, message?: string, statusCode = 200) {
  const response: ApiResponse<T> = { success: true, data }
  if (message) response.message = message
  res.status(statusCode).json(response)
}

export function error(res: Response, message: string, statusCode = 400) {
  const response: ApiResponse = { success: false, error: message }
  res.status(statusCode).json(response)
}
