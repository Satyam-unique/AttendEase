import env from '../config/env.js';
import { sendError } from '../utils/apiResponse.js';

export function notFoundHandler(req, res) {
  return sendError(res, 404, `Route not found: ${req.method} ${req.originalUrl}`);
}

export function errorHandler(err, _req, res, _next) {
  let statusCode = err.statusCode || 500;
  let message = err.message || 'Internal server error';
  let errors = err.errors || null;

  // Mongoose invalid ObjectId
  if (err.name === 'CastError') {
    statusCode = 400;
    message = `Invalid ${err.path}: ${err.value}`;
  }

  // Mongoose duplicate key error
  if (err.code === 11000) {
    statusCode = 409;
    const keyPattern = err.keyPattern || {};
    if (keyPattern.email) {
      message = 'An account with this email already exists.';
    } else if (keyPattern.studentId) {
      message = 'An account with this student ID already exists.';
    } else if (keyPattern.scheduleSlotId) {
      message = 'Attendance for this scheduled class on this date is already marked.';
    } else if (keyPattern.classNumber) {
      message = 'Attendance for this subject, date, and class number already exists.';
    } else if (keyPattern.semesterNumber) {
      message = 'This semester already exists for the specified academic year.';
    } else if (keyPattern.subjectCode) {
      message = 'A subject with this code and type already exists in this semester.';
    } else {
      message = 'Duplicate record conflict.';
    }
  }

  // Mongoose schema validation error
  if (err.name === 'ValidationError') {
    statusCode = 400;
    const validationErrors = Object.values(err.errors).map((val) => ({
      field: val.path,
      message: val.message
    }));
    message = validationErrors[0]?.message || 'Validation failed';
    errors = validationErrors;
  }

  if (statusCode >= 500 && env.nodeEnv !== 'test') {
    console.error('[Server Error]', err.message);
  }

  return sendError(res, statusCode, message, errors);
}
