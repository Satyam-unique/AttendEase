import { Router } from 'express';
import { body, param, query } from 'express-validator';
import {
  getSchedule,
  getTodaySchedule,
  createScheduleSlot,
  importSchedule,
  updateScheduleSlot,
  deleteScheduleSlot
} from '../controllers/scheduleController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.use(protect);

router.get(
  '/',
  [query('semesterId').optional().isMongoId().withMessage('Invalid semesterId')],
  validateRequest,
  getSchedule
);

router.get(
  '/today',
  [query('semesterId').optional().isMongoId().withMessage('Invalid semesterId')],
  validateRequest,
  getTodaySchedule
);

router.post(
  '/',
  [
    body('semesterId').optional().isMongoId().withMessage('Invalid semesterId'),
    body('subjectId')
      .notEmpty()
      .withMessage('Subject ID is required')
      .isMongoId()
      .withMessage('Invalid subject ID'),
    body('dayOfWeek').notEmpty().withMessage('Day of week is required'),
    body('startTime')
      .trim()
      .matches(/^\d{2}:\d{2}$/)
      .withMessage('Start time must be in HH:mm format'),
    body('endTime')
      .trim()
      .matches(/^\d{2}:\d{2}$/)
      .withMessage('End time must be in HH:mm format'),
    body('sessionType')
      .optional()
      .isIn(['Lecture', 'Practical', 'Tutorial'])
      .withMessage('sessionType must be Lecture, Practical, or Tutorial')
  ],
  validateRequest,
  createScheduleSlot
);

router.post(
  '/import',
  [
    body('semesterId').optional().isMongoId().withMessage('Invalid semesterId'),
    body('replaceExisting').optional().isBoolean(),
    body('slots')
      .isArray({ min: 1, max: 100 })
      .withMessage('slots must be an array with 1 to 100 schedule items')
  ],
  validateRequest,
  importSchedule
);

router.put(
  '/:id',
  [
    param('id').isMongoId().withMessage('Invalid schedule slot ID'),
    body('subjectId').optional().isMongoId().withMessage('Invalid subjectId'),
    body('startTime')
      .optional()
      .trim()
      .matches(/^\d{2}:\d{2}$/)
      .withMessage('Start time must be in HH:mm format'),
    body('endTime')
      .optional()
      .trim()
      .matches(/^\d{2}:\d{2}$/)
      .withMessage('End time must be in HH:mm format'),
    body('sessionType')
      .optional()
      .isIn(['Lecture', 'Practical', 'Tutorial'])
      .withMessage('sessionType must be Lecture, Practical, or Tutorial')
  ],
  validateRequest,
  updateScheduleSlot
);

router.delete(
  '/:id',
  [param('id').isMongoId().withMessage('Invalid schedule slot ID')],
  validateRequest,
  deleteScheduleSlot
);

export default router;
