import { Request, Response, NextFunction } from 'express'
import { verifyToken, TokenPayload } from '../utils/jwt'
import { error } from '../utils/response'

export interface AuthRequest extends Request {
  user?: TokenPayload
}

export function authMiddleware(req: AuthRequest, res: Response, next: NextFunction) {
  const authHeader = req.headers.authorization
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return error(res, '未提供认证令牌', 401)
  }

  const token = authHeader.substring(7)
  try {
    const decoded = verifyToken(token)
    req.user = decoded
    next()
  } catch {
    return error(res, '令牌无效或已过期', 401)
  }
}

export function roleMiddleware(...allowedRoles: string[]) {
  return (req: AuthRequest, res: Response, next: NextFunction) => {
    if (!req.user) {
      return error(res, '未认证', 401)
    }
    if (!allowedRoles.includes(req.user.role)) {
      return error(res, '权限不足', 403)
    }
    next()
  }
}
