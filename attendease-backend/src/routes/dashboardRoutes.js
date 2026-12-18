import { Router } from 'express';
import { param, query } from 'express-validator';
import { getDashboard, getSubjectDashboard } from '../controllers/dashboardController.js';
import { protect } from '../middleware/authMiddleware.js';
import { validateRequest } from '../middleware/validateMiddleware.js';

const router = Router();

router.use(protect);

router.get(
  '/',
  [query('semesterId').optional().isMongoId().withMessage('Invalid semesterId')],
  validateRequest,
  getDashboard
);

router.get(
  '/subjects/:subjectId',
  [param('subjectId').isMongoId().withMessage('Invalid subject ID')],
  validateRequest,
  getSubjectDashboard
);

export default router;
