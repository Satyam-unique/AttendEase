import { Router } from 'express';
import { body, param, query } from 'express-validator';
import {
  getAttendance,
  markAttendance,
  updateAttendance,
  deleteAttendance
} from '../controllers/attendanceController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.use(protect);

router.get(
  '/',
  [
    query('semesterId').optional().isMongoId().withMessage('Invalid semesterId'),
    query('subjectId').optional().isMongoId().withMessage('Invalid subjectId'),
    query('status')
      .optional()
      .isIn(['Present', 'Absent', 'Cancelled', 'Cancel'])
      .withMessage('Status must be Present, Absent, or Cancelled')
  ],
  validateRequest,
  getAttendance
);

router.post(
  '/',
  [
    body('subjectId')
      .optional()
      .isMongoId()
      .withMessage('Invalid subject ID'),
    body('scheduleSlotId')
      .optional()
      .isMongoId()
      .withMessage('Invalid scheduleSlotId'),
    body('date')
      .trim()
      .notEmpty()
      .withMessage('Date is required')
      .matches(/^\d{4}-\d{2}-\d{2}$/)
      .withMessage('Date must be in YYYY-MM-DD format'),
    body('classes')
      .optional()
      .isArray({ min: 1, max: 20 })
      .withMessage('Classes must be a non-empty array (max 20 per submission)'),
    body('classNumber')
      .optional()
      .isInt({ min: 1 })
      .withMessage('Class number must be an integer >= 1'),
    body('status')
      .optional()
      .isIn(['Present', 'Absent', 'Cancelled', 'Cancel'])
      .withMessage('Status must be Present, Absent, or Cancelled')
  ],
  validateRequest,
  markAttendance
);

router.put(
  '/:id',
  [
    param('id').isMongoId().withMessage('Invalid attendance record ID'),
    body('status')
      .optional()
      .isIn(['Present', 'Absent', 'Cancelled', 'Cancel'])
      .withMessage('Status must be Present, Absent, or Cancelled'),
    body('date')
      .optional()
      .trim()
      .matches(/^\d{4}-\d{2}-\d{2}$/)
      .withMessage('Date must be in YYYY-MM-DD format'),
    body('classNumber')
      .optional()
      .isInt({ min: 1 })
      .withMessage('Class number must be an integer >= 1')
  ],
  validateRequest,
  updateAttendance
);

router.delete(
  '/:id',
  [param('id').isMongoId().withMessage('Invalid attendance record ID')],
  validateRequest,
  deleteAttendance
);

export default router;
