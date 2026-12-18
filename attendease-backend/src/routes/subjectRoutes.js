import { Router } from 'express';
import { body, param, query } from 'express-validator';
import {
  getSubjects,
  createSubject,
  updateSubject,
  deleteSubject
} from '../controllers/subjectController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.use(protect);

router.get(
  '/',
  [
    query('semesterId')
      .optional()
      .isMongoId()
      .withMessage('Invalid semesterId query parameter')
  ],
  validateRequest,
  getSubjects
);

router.post(
  '/',
  [
    body('semesterId')
      .optional()
      .isMongoId()
      .withMessage('Invalid semester ID'),
    body('subjectName')
      .trim()
      .notEmpty()
      .withMessage('Subject name is required')
      .isLength({ min: 1, max: 120 })
      .withMessage('Subject name must not exceed 120 characters'),
    body('subjectCode')
      .trim()
      .notEmpty()
      .withMessage('Subject code is required')
      .isLength({ min: 1, max: 30 })
      .withMessage('Subject code must not exceed 30 characters'),
    body('subjectType')
      .optional()
      .isIn(['Theory', 'Practical'])
      .withMessage('Subject type must be Theory or Practical')
  ],
  validateRequest,
  createSubject
);

router.put(
  '/:id',
  [
    param('id').isMongoId().withMessage('Invalid subject ID'),
    body('subjectName')
      .optional()
      .trim()
      .notEmpty()
      .withMessage('Subject name cannot be empty')
      .isLength({ min: 1, max: 120 })
      .withMessage('Subject name must not exceed 120 characters'),
    body('subjectCode')
      .optional()
      .trim()
      .notEmpty()
      .withMessage('Subject code cannot be empty')
      .isLength({ min: 1, max: 30 })
      .withMessage('Subject code must not exceed 30 characters'),
    body('subjectType')
      .optional()
      .isIn(['Theory', 'Practical'])
      .withMessage('Subject type must be Theory or Practical')
  ],
  validateRequest,
  updateSubject
);

router.delete(
  '/:id',
  [param('id').isMongoId().withMessage('Invalid subject ID')],
  validateRequest,
  deleteSubject
);

export default router;
