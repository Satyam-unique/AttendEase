import { validationResult } from 'express-validator';
import { AppError } from '../utils/appError.js';

export function validateRequest(req, _res, next) {
  const result = validationResult(req);
  if (!result.isEmpty()) {
    const formattedErrors = result.array().map((err) => ({
      field: err.path,
      message: err.msg
    }));
    return next(new AppError(formattedErrors[0].message, 400, formattedErrors));
  }
  return next();
}
