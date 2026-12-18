import { Router } from 'express';
import { body } from 'express-validator';
import { getProfile, updateProfile } from '../controllers/userController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.use(protect);

router.get('/profile', getProfile);

router.put(
  '/profile',
  [
    body('name')
      .optional()
      .trim()
      .isLength({ min: 2, max: 100 })
      .withMessage('Name must be between 2 and 100 characters'),
    body('college')
      .optional()
      .trim()
      .isLength({ min: 2, max: 150 })
      .withMessage('College name must be between 2 and 150 characters'),
    body('course')
      .optional()
      .trim()
      .isLength({ min: 2, max: 120 })
      .withMessage('Course must be between 2 and 120 characters'),
    body('attendanceTarget')
      .optional()
      .isFloat({ min: 1, max: 100 })
      .withMessage('Attendance target must be between 1 and 100')
  ],
  validateRequest,
  updateProfile
);

export default router;
