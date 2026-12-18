import { Router } from 'express';
import { body, param } from 'express-validator';
import {
  getSemesters,
  createSemester,
  updateSemester,
  activateSemester,
  deleteSemester
} from '../controllers/semesterController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.use(protect);

router.get('/', getSemesters);

router.post(
  '/',
  [
    body('semesterNumber')
      .notEmpty()
      .withMessage('Semester number is required')
      .isInt({ min: 1, max: 20 })
      .withMessage('Semester number must be an integer between 1 and 20'),
    body('academicYear')
      .trim()
      .notEmpty()
      .withMessage('Academic year is required')
      .isLength({ min: 4, max: 30 })
      .withMessage('Academic year must be between 4 and 30 characters'),
    body('isActive')
      .optional()
      .isBoolean()
      .withMessage('isActive must be a boolean')
  ],
  validateRequest,
  createSemester
);

router.put(
  '/:id',
  [
    param('id').isMongoId().withMessage('Invalid semester ID'),
    body('semesterNumber')
      .optional()
      .isInt({ min: 1, max: 20 })
      .withMessage('Semester number must be an integer between 1 and 20'),
    body('academicYear')
      .optional()
      .trim()
      .isLength({ min: 4, max: 30 })
      .withMessage('Academic year must be between 4 and 30 characters'),
    body('isActive')
      .optional()
      .isBoolean()
      .withMessage('isActive must be a boolean')
  ],
  validateRequest,
  updateSemester
);

router.patch(
  '/:id/activate',
  [param('id').isMongoId().withMessage('Invalid semester ID')],
  validateRequest,
  activateSemester
);

router.delete(
  '/:id',
  [param('id').isMongoId().withMessage('Invalid semester ID')],
  validateRequest,
  deleteSemester
);

export default router;
