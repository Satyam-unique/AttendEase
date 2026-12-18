export function sendSuccess(res, statusCode = 200, message = 'Operation successful', data = {}) {
  return res.status(statusCode).json({
    success: true,
    message,
    data
  });
}

export function sendError(res, statusCode = 500, message = 'Internal server error', errors = null) {
  const payload = {
    success: false,
    message
  };
  if (errors) {
    payload.errors = errors;
  }
  return res.status(statusCode).json(payload);
}
