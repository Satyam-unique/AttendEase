import mongoose from 'mongoose';
import Semester from '../models/Semester.js';
import Subject from '../models/Subject.js';
import Attendance from '../models/Attendance.js';
import { calculateAttendanceMetrics } from '../services/attendanceCalculationService.js';
import {
  getDayInfoFromIsoDate,
  getScheduleForDate,
  getTodayIsoLocal
} from '../services/scheduleService.js';
import { sendSuccess } from '../utils/apiResponse.js';
import { AppError } from '../utils/appError.js';

export async function getDashboard(req, res, next) {
  try {
    const { semesterId, date } = req.query;
    const targetPercentage = req.user.attendanceTarget ?? 75;
    const scheduleDate = date && /^\d{4}-\d{2}-\d{2}$/.test(date) ? date : getTodayIsoLocal();

    let targetSemester = null;
    if (semesterId) {
      targetSemester = await Semester.findOne({ _id: semesterId, userId: req.userId }).lean();
      if (!targetSemester) {
        return next(new AppError('Semester not found.', 404));
      }
    } else {
      targetSemester = await Semester.findOne({ userId: req.userId, isActive: true }).lean();
    }

    if (!targetSemester) {
      const emptyOverall = calculateAttendanceMetrics(0, 0, targetPercentage);
      const dayInfo = getDayInfoFromIsoDate(scheduleDate);
      return sendSuccess(res, 200, 'Dashboard loaded (no active semester)', {
        user: req.user.toJSON(),
        activeSemester: null,
        overall: emptyOverall,
        subjects: [],
        warnings: [],
        todaySchedule: {
          date: scheduleDate,
          dayOfWeek: dayInfo.dayOfWeek,
          dayName: dayInfo.dayName,
          slots: []
        }
      });
    }

    const subjects = await Subject.find({
      userId: req.userId,
      semesterId: targetSemester._id
    })
      .sort({ subjectName: 1 })
      .lean();

    const stats = await Attendance.aggregate([
      {
        $match: {
          userId: new mongoose.Types.ObjectId(req.userId),
          semesterId: new mongoose.Types.ObjectId(targetSemester._id)
        }
      },
      {
        $group: {
          _id: '$subjectId',
          // Cancelled classes must not be counted in conducted totalClasses; duration-weighted via classCount
          totalClasses: {
            $sum: {
              $cond: [
                { $in: ['$status', ['Present', 'Absent']] },
                { $ifNull: ['$classCount', 1] },
                0
              ]
            }
          },
          presentClasses: {
            $sum: {
              $cond: [
                { $eq: ['$status', 'Present'] },
                { $ifNull: ['$classCount', 1] },
                0
              ]
            }
          }
        }
      }
    ]);

    const statsMap = new Map(stats.map((s) => [s._id.toString(), s]));

    let sumPresent = 0;
    let sumTotal = 0;
    const warnings = [];

    const subjectCards = subjects.map((subject) => {
      const stat = statsMap.get(subject._id.toString());
      const present = stat ? stat.presentClasses : 0;
      const total = stat ? stat.totalClasses : 0;

      sumPresent += present;
      sumTotal += total;

      const metrics = calculateAttendanceMetrics(present, total, targetPercentage);

      if (total > 0 && !metrics.calculator.isTargetAchieved) {
        warnings.push({
          subjectId: subject._id,
          subjectName: subject.subjectName,
          subjectCode: subject.subjectCode,
          attendancePercentage: metrics.attendancePercentage,
          targetPercentage,
          classesNeeded: metrics.calculator.classesNeeded,
          isTargetReachable: metrics.calculator.isTargetReachable
        });
      }

      return {
        ...subject,
        ...metrics
      };
    });

    // Overall attendance is weighted using actual class counts (never averaged across subjects)
    const overall = calculateAttendanceMetrics(sumPresent, sumTotal, targetPercentage);
    const todaySchedule = await getScheduleForDate(
      req.userId,
      targetSemester._id,
      scheduleDate
    );

    return sendSuccess(res, 200, 'Dashboard fetched successfully', {
      user: req.user.toJSON(),
      activeSemester: targetSemester,
      overall,
      subjects: subjectCards,
      warnings,
      todaySchedule
    });
  } catch (error) {
    return next(error);
  }
}

export async function getSubjectDashboard(req, res, next) {
  try {
    const { subjectId } = req.params;
    const targetPercentage = req.user.attendanceTarget ?? 75;

    const subject = await Subject.findOne({ _id: subjectId, userId: req.userId }).lean();
    if (!subject) {
      return next(new AppError('Subject not found.', 404));
    }

    const records = await Attendance.find({
      userId: req.userId,
      subjectId: subject._id
    })
      .sort({ date: -1, classNumber: 1 })
      .lean();

    const conductedRecords = records.filter(
      (r) => r.status === 'Present' || r.status === 'Absent'
    );
    const totalClasses = conductedRecords.reduce((sum, r) => sum + (r.classCount || 1), 0);
    const presentClasses = conductedRecords
      .filter((r) => r.status === 'Present')
      .reduce((sum, r) => sum + (r.classCount || 1), 0);
    const metrics = calculateAttendanceMetrics(presentClasses, totalClasses, targetPercentage);

    return sendSuccess(res, 200, 'Subject dashboard fetched successfully', {
      subject: {
        ...subject,
        ...metrics
      },
      records
    });
  } catch (error) {
    return next(error);
  }
}
