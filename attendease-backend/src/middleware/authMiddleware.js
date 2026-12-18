import User from '../models/User.js';
import { verifyToken } from '../utils/jwt.js';
import { AppError } from '../utils/appError.js';

export async function protect(req, _res, next) {
  try {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      return next(new AppError('Authentication required. Please log in.', 401));
    }

    const token = authHeader.slice(7).trim();
    if (!token) {
      return next(new AppError('Authentication token is missing.', 401));
    }

    const decoded = verifyToken(token);
    if (!decoded?.sub) {
      return next(new AppError('Invalid authentication token.', 401));
    }

    const user = await User.findById(decoded.sub);
    if (!user) {
      return next(new AppError('User belonging to this token no longer exists.', 401));
    }

    // Ownership is always derived from the verified JWT user, never from client params/body
    req.user = user;
    req.userId = user._id;
    return next();
  } catch (error) {
    if (error.name === 'TokenExpiredError') {
      return next(new AppError('Session expired. Please log in again.', 401));
    }
    if (error.name === 'JsonWebTokenError') {
      return next(new AppError('Invalid authentication token.', 401));
    }
    return next(error);
  }
}
