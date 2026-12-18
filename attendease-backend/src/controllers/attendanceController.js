import Attendance from '../models/Attendance.js';
import Semester from '../models/Semester.js';
import Subject from '../models/Subject.js';
import { sendSuccess } from '../utils/apiResponse.js';
import { AppError } from '../utils/appError.js';

function isValidCalendarDate(dateStr) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) return false;
  const [year, month, day] = dateStr.split('-').map(Number);
  const dt = new Date(Date.UTC(year, month - 1, day));
  return (
    dt.getUTCFullYear() === year &&
    dt.getUTCMonth() === month - 1 &&
    dt.getUTCDate() === day
  );
}

export async function getAttendance(req, res, next) {
  try {
    const { semesterId, subjectId, date, month, status, all } = req.query;
    const filter = { userId: req.userId };

    if (subjectId) {
      const subject = await Subject.findOne({ _id: subjectId, userId: req.userId });
      if (!subject) {
        return next(new AppError('Subject not found.', 404));
      }
      filter.subjectId = subject._id;
    } else if (all !== 'true') {
      if (semesterId) {
        const semester = await Semester.findOne({ _id: semesterId, userId: req.userId });
        if (!semester) {
          return next(new AppError('Semester not found.', 404));
        }
        filter.semesterId = semester._id;
      } else {
        const activeSemester = await Semester.findOne({ userId: req.userId, isActive: true });
        if (!activeSemester) {
          return sendSuccess(res, 200, 'No active semester found', { records: [] });
        }
        filter.semesterId = activeSemester._id;
      }
    }

    if (date) {
      if (!isValidCalendarDate(date)) {
        return next(new AppError('Invalid date format. Use YYYY-MM-DD.', 400));
      }
      filter.date = date;
    } else if (month) {
      if (!/^\d{4}-\d{2}$/.test(month)) {
        return next(new AppError('Invalid month format. Use YYYY-MM.', 400));
      }
      filter.date = { $gte: `${month}-01`, $lte: `${month}-31` };
    }

    if (status) {
      filter.status = status;
    }

    const records = await Attendance.find(filter)
      .populate('subjectId', 'subjectName subjectCode subjectType')
      .sort({ date: -1, classNumber: 1 })
      .lean();

    const formatted = records.map((rec) => ({
      _id: rec._id,
      userId: rec.userId,
      semesterId: rec.semesterId,
      subjectId: rec.subjectId?._id || rec.subjectId,
      subject: rec.subjectId && typeof rec.subjectId === 'object' ? rec.subjectId : null,
      date: rec.date,
      classNumber: rec.classNumber,
      status: rec.status,
      createdAt: rec.createdAt,
      updatedAt: rec.updatedAt
    }));

    return sendSuccess(res, 200, 'Attendance records fetched successfully', {
      records: formatted
    });
  } catch (error) {
    return next(error);
  }
}

export async function markAttendance(req, res, next) {
  try {
    const { subjectId, date, classNumber, status, classes } = req.body;

    if (!isValidCalendarDate(date)) {
      return next(new AppError('Invalid calendar date. Use YYYY-MM-DD.', 400));
    }

    const subject = await Subject.findOne({ _id: subjectId, userId: req.userId });
    if (!subject) {
      return next(new AppError('Subject not found or does not belong to your account.', 404));
    }

    let entriesToCreate = [];
    if (Array.isArray(classes) && classes.length > 0) {
      entriesToCreate = classes.map((item) => ({
        classNumber: Number(item.classNumber),
        status: item.status
      }));
    } else if (classNumber !== undefined && status !== undefined) {
      entriesToCreate = [{ classNumber: Number(classNumber), status }];
    } else {
      return next(
        new AppError('Provide either classes array or classNumber and status.', 400)
      );
    }

    // Check for duplicate classNumbers within the submitted batch
    const seenClassNumbers = new Set();
    for (const entry of entriesToCreate) {
      if (!Number.isInteger(entry.classNumber) || entry.classNumber < 1) {
        return next(new AppError('Each classNumber must be an integer >= 1.', 400));
      }
      if (!['Present', 'Absent'].includes(entry.status)) {
        return next(new AppError('Each status must be Present or Absent.', 400));
      }
      if (seenClassNumbers.has(entry.classNumber)) {
        return next(
          new AppError(`Duplicate class number ${entry.classNumber} in request.`, 400)
        );
      }
      seenClassNumbers.add(entry.classNumber);
    }

    // Pre-check existing entries so batch inserts fail atomically on duplicate
    const requestedClassNums = Array.from(seenClassNumbers);
    const existing = await Attendance.find({
      userId: req.userId,
      subjectId: subject._id,
      date,
      classNumber: { $in: requestedClassNums }
    }).lean();

    if (existing.length > 0) {
      const existingNums = existing.map((e) => e.classNumber).sort((a, b) => a - b);
      return next(
        new AppError(
          `Attendance already marked for ${subject.subjectName} on ${date} (Class ${existingNums.join(', ')}). Edit existing records instead.`,
          409
        )
      );
    }

    const docs = entriesToCreate.map((entry) => ({
      userId: req.userId,
      semesterId: subject.semesterId,
      subjectId: subject._id,
      date,
      classNumber: entry.classNumber,
      status: entry.status
    }));

    const created = await Attendance.insertMany(docs, { ordered: true });

    return sendSuccess(res, 201, 'Attendance marked successfully', {
      records: created.map((doc) => doc.toJSON())
    });
  } catch (error) {
    return next(error);
  }
}

export async function updateAttendance(req, res, next) {
  try {
    const { id } = req.params;
    const { status, date, classNumber } = req.body;

    const record = await Attendance.findOne({ _id: id, userId: req.userId });
    if (!record) {
      return next(new AppError('Attendance record not found.', 404));
    }

    if (date !== undefined) {
      if (!isValidCalendarDate(date)) {
        return next(new AppError('Invalid calendar date. Use YYYY-MM-DD.', 400));
      }
      record.date = date;
    }
    if (classNumber !== undefined) {
      record.classNumber = Number(classNumber);
    }
    if (status !== undefined) {
      record.status = status;
    }

    await record.save();

    return sendSuccess(res, 200, 'Attendance record updated successfully', {
      record: record.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function deleteAttendance(req, res, next) {
  try {
    const { id } = req.params;

    const deleted = await Attendance.findOneAndDelete({ _id: id, userId: req.userId });
    if (!deleted) {
      return next(new AppError('Attendance record not found.', 404));
    }

    return sendSuccess(res, 200, 'Attendance record deleted successfully', {
      deletedAttendanceId: id
    });
  } catch (error) {
    return next(error);
  }
}
