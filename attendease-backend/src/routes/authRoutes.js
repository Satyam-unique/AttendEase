import { Router } from 'express';
import { body } from 'express-validator';
import { register, login, getMe } from '../controllers/authController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.post(
  '/register',
  [
    body('name')
      .trim()
      .notEmpty()
      .withMessage('Full name is required')
      .isLength({ min: 2, max: 100 })
      .withMessage('Name must be between 2 and 100 characters'),
    body('email')
      .trim()
      .notEmpty()
      .withMessage('Email address is required')
      .isEmail()
      .withMessage('Please enter a valid email address'),
    body('studentId')
      .trim()
      .notEmpty()
      .withMessage('Student ID is required')
      .isLength({ min: 2, max: 50 })
      .withMessage('Student ID must be between 2 and 50 characters'),
    body('password')
      .notEmpty()
      .withMessage('Password is required')
      .isLength({ min: 6, max: 128 })
      .withMessage('Password must be at least 6 characters'),
    body('confirmPassword')
      .notEmpty()
      .withMessage('Confirm password is required')
      .custom((value, { req }) => value === req.body.password)
      .withMessage('Password and confirm password do not match'),
    body('college')
      .trim()
      .notEmpty()
      .withMessage('College name is required')
      .isLength({ min: 2, max: 150 })
      .withMessage('College name must be between 2 and 150 characters'),
    body('course')
      .trim()
      .notEmpty()
      .withMessage('Course / Branch is required')
      .isLength({ min: 2, max: 120 })
      .withMessage('Course must be between 2 and 120 characters'),
    body('attendanceTarget')
      .optional()
      .isFloat({ min: 1, max: 100 })
      .withMessage('Attendance target must be between 1 and 100')
  ],
  validateRequest,
  register
);

router.post(
  '/login',
  [
    body('identifier')
      .trim()
      .notEmpty()
      .withMessage('Email or Student ID is required'),
    body('password')
      .notEmpty()
      .withMessage('Password is required')
  ],
  validateRequest,
  login
);

router.get('/me', protect, getMe);

export default router;
