import mongoose from 'mongoose';
import Semester from '../models/Semester.js';
import Subject from '../models/Subject.js';
import Attendance from '../models/Attendance.js';
import ScheduleSlot from '../models/ScheduleSlot.js';
import { sendSuccess } from '../utils/apiResponse.js';
import { AppError } from '../utils/appError.js';

export async function getSemesters(req, res, next) {
  try {
    const semesters = await Semester.find({ userId: req.userId })
      .sort({ isActive: -1, academicYear: -1, semesterNumber: -1 })
      .lean();

    const semesterIds = semesters.map((s) => s._id);
    const subjectCounts = await Subject.aggregate([
      {
        $match: {
          userId: new mongoose.Types.ObjectId(req.userId),
          semesterId: { $in: semesterIds }
        }
      },
      {
        $group: {
          _id: '$semesterId',
          count: { $sum: 1 }
        }
      }
    ]);

    const countMap = new Map(subjectCounts.map((item) => [item._id.toString(), item.count]));
    const enriched = semesters.map((sem) => ({
      ...sem,
      subjectCount: countMap.get(sem._id.toString()) || 0
    }));

    return sendSuccess(res, 200, 'Semesters fetched successfully', {
      semesters: enriched
    });
  } catch (error) {
    return next(error);
  }
}

export async function createSemester(req, res, next) {
  try {
    const { semesterNumber, academicYear, isActive } = req.body;

    const existingCount = await Semester.countDocuments({ userId: req.userId });
    const shouldActivate = isActive === true || (existingCount === 0 && isActive !== false);

    if (shouldActivate) {
      await Semester.updateMany(
        { userId: req.userId, isActive: true },
        { $set: { isActive: false } }
      );
    }

    const semester = await Semester.create({
      userId: req.userId,
      semesterNumber: Number(semesterNumber),
      academicYear: academicYear.trim(),
      isActive: shouldActivate
    });

    return sendSuccess(res, 201, 'Semester created successfully', {
      semester: semester.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function updateSemester(req, res, next) {
  try {
    const { id } = req.params;
    const { semesterNumber, academicYear, isActive } = req.body;

    const semester = await Semester.findOne({ _id: id, userId: req.userId });
    if (!semester) {
      return next(new AppError('Semester not found.', 404));
    }

    if (semesterNumber !== undefined) {
      semester.semesterNumber = Number(semesterNumber);
    }
    if (academicYear !== undefined) {
      semester.academicYear = academicYear.trim();
    }
    if (isActive !== undefined) {
      if (isActive === true && !semester.isActive) {
        await Semester.updateMany(
          { userId: req.userId, _id: { $ne: semester._id }, isActive: true },
          { $set: { isActive: false } }
        );
      }
      semester.isActive = Boolean(isActive);
    }

    await semester.save();

    return sendSuccess(res, 200, 'Semester updated successfully', {
      semester: semester.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function activateSemester(req, res, next) {
  try {
    const { id } = req.params;

    const semester = await Semester.findOne({ _id: id, userId: req.userId });
    if (!semester) {
      return next(new AppError('Semester not found.', 404));
    }

    await Semester.updateMany(
      { userId: req.userId, _id: { $ne: semester._id }, isActive: true },
      { $set: { isActive: false } }
    );

    semester.isActive = true;
    await semester.save();

    return sendSuccess(res, 200, 'Active semester switched successfully', {
      semester: semester.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function deleteSemester(req, res, next) {
  try {
    const { id } = req.params;

    const semester = await Semester.findOne({ _id: id, userId: req.userId });
    if (!semester) {
      return next(new AppError('Semester not found.', 404));
    }

    const wasActive = semester.isActive;

    await Attendance.deleteMany({ userId: req.userId, semesterId: semester._id });
    await ScheduleSlot.deleteMany({ userId: req.userId, semesterId: semester._id });
    await Subject.deleteMany({ userId: req.userId, semesterId: semester._id });
    await Semester.deleteOne({ _id: semester._id, userId: req.userId });

    if (wasActive) {
      const nextSemester = await Semester.findOne({ userId: req.userId }).sort({
        academicYear: -1,
        semesterNumber: -1
      });
      if (nextSemester) {
        nextSemester.isActive = true;
        await nextSemester.save();
      }
    }

    return sendSuccess(res, 200, 'Semester and its related records deleted successfully', {
      deletedSemesterId: id
    });
  } catch (error) {
    return next(error);
  }
}
