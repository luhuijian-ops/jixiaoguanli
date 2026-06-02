import { Request, Response, NextFunction } from 'express'
import { error } from '../utils/response'

export function errorHandler(
  err: Error,
  _req: Request,
  res: Response,
  _next: NextFunction
) {
  console.error('Error:', err)

  if (err.name === 'ZodError') {
    return error(res, `参数验证失败: ${err.message}`, 400)
  }

  if (err.name === 'PrismaClientKnownRequestError') {
    return error(res, '数据库操作失败', 500)
  }

  error(res, err.message || '服务器内部错误', 500)
}
