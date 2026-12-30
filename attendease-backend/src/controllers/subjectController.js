import mongoose from 'mongoose';
import Subject from '../models/Subject.js';
import Semester from '../models/Semester.js';
import Attendance from '../models/Attendance.js';
import ScheduleSlot from '../models/ScheduleSlot.js';
import { sendSuccess } from '../utils/apiResponse.js';
import { AppError } from '../utils/appError.js';

async function resolveTargetSemester(userId, requestedSemesterId) {
  if (requestedSemesterId) {
    const sem = await Semester.findOne({ _id: requestedSemesterId, userId });
    if (!sem) {
      throw new AppError('Semester not found or does not belong to your account.', 404);
    }
    return sem;
  }

  const activeSem = await Semester.findOne({ userId, isActive: true });
  return activeSem;
}

export async function getSubjects(req, res, next) {
  try {
    const { semesterId, all } = req.query;
    const filter = { userId: req.userId };

    if (all === 'true') {
      // Return all subjects across semesters for this user
    } else if (semesterId) {
      const semester = await Semester.findOne({ _id: semesterId, userId: req.userId });
      if (!semester) {
        return next(new AppError('Semester not found.', 404));
      }
      filter.semesterId = semester._id;
    } else {
      const activeSemester = await Semester.findOne({ userId: req.userId, isActive: true });
      if (!activeSemester) {
        return sendSuccess(res, 200, 'No active semester found', {
          subjects: [],
          semester: null
        });
      }
      filter.semesterId = activeSemester._id;
    }

    const subjects = await Subject.find(filter).sort({ subjectName: 1 }).lean();
    const subjectIds = subjects.map((s) => s._id);

    const stats = await Attendance.aggregate([
      {
        $match: {
          userId: new mongoose.Types.ObjectId(req.userId),
          subjectId: { $in: subjectIds }
        }
      },
      {
        $group: {
          _id: '$subjectId',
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
          },
          absentClasses: {
            $sum: {
              $cond: [
                { $eq: ['$status', 'Absent'] },
                { $ifNull: ['$classCount', 1] },
                0
              ]
            }
          }
        }
      }
    ]);

    const statsMap = new Map(stats.map((item) => [item._id.toString(), item]));

    const enrichedSubjects = subjects.map((subject) => {
      const s = statsMap.get(subject._id.toString());
      const totalClasses = s ? s.totalClasses : 0;
      const presentClasses = s ? s.presentClasses : 0;
      const absentClasses = s ? s.absentClasses : 0;
      const attendancePercentage =
        totalClasses > 0 ? Number(((presentClasses / totalClasses) * 100).toFixed(2)) : null;

      return {
        ...subject,
        totalClasses,
        presentClasses,
        absentClasses,
        attendancePercentage
      };
    });

    return sendSuccess(res, 200, 'Subjects fetched successfully', {
      subjects: enrichedSubjects
    });
  } catch (error) {
    return next(error);
  }
}

export async function createSubject(req, res, next) {
  try {
    const { semesterId, subjectName, subjectCode, subjectType } = req.body;

    const targetSemester = await resolveTargetSemester(req.userId, semesterId);
    if (!targetSemester) {
      return next(
        new AppError('Please create and activate a semester before adding subjects.', 400)
      );
    }

    const subject = await Subject.create({
      userId: req.userId,
      semesterId: targetSemester._id,
      subjectName: subjectName.trim(),
      subjectCode: subjectCode.trim().toUpperCase(),
      subjectType: subjectType || 'Theory'
    });

    return sendSuccess(res, 201, 'Subject created successfully', {
      subject: {
        ...subject.toJSON(),
        totalClasses: 0,
        presentClasses: 0,
        absentClasses: 0,
        attendancePercentage: null
      }
    });
  } catch (error) {
    return next(error);
  }
}

export async function updateSubject(req, res, next) {
  try {
    const { id } = req.params;
    const { subjectName, subjectCode, subjectType } = req.body;

    const subject = await Subject.findOne({ _id: id, userId: req.userId });
    if (!subject) {
      return next(new AppError('Subject not found.', 404));
    }

    if (subjectName !== undefined) subject.subjectName = subjectName.trim();
    if (subjectCode !== undefined) subject.subjectCode = subjectCode.trim().toUpperCase();
    if (subjectType !== undefined) subject.subjectType = subjectType;

    await subject.save();

    return sendSuccess(res, 200, 'Subject updated successfully', {
      subject: subject.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function deleteSubject(req, res, next) {
  try {
    const { id } = req.params;

    const subject = await Subject.findOne({ _id: id, userId: req.userId });
    if (!subject) {
      return next(new AppError('Subject not found.', 404));
    }

    await Attendance.deleteMany({ userId: req.userId, subjectId: subject._id });
    await ScheduleSlot.deleteMany({ userId: req.userId, subjectId: subject._id });
    await Subject.deleteOne({ _id: subject._id, userId: req.userId });

    return sendSuccess(res, 200, 'Subject and its attendance records deleted successfully', {
      deletedSubjectId: id
    });
  } catch (error) {
    return next(error);
  }
}
