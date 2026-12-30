import ScheduleSlot, { DAY_NAMES } from '../models/ScheduleSlot.js';
import Semester from '../models/Semester.js';
import Subject from '../models/Subject.js';
import {
  computeClassCountFromTimes,
  getScheduleForDate,
  getTodayIsoLocal
} from '../services/scheduleService.js';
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

function normalizeDayOfWeek(dayInput) {
  if (typeof dayInput === 'number' && Number.isInteger(dayInput) && dayInput >= 1 && dayInput <= 7) {
    return dayInput;
  }
  const str = String(dayInput || '').trim().toLowerCase();
  const num = Number(str);
  if (Number.isInteger(num) && num >= 1 && num <= 7) {
    return num;
  }
  const idx = DAY_NAMES.findIndex(
    (name) => name.toLowerCase() === str || name.slice(0, 3).toLowerCase() === str
  );
  return idx >= 0 ? idx + 1 : null;
}

function isValidTimeRange(startTime, endTime) {
  if (!/^\d{2}:\d{2}$/.test(startTime) || !/^\d{2}:\d{2}$/.test(endTime)) return false;
  const [sh, sm] = startTime.split(':').map(Number);
  const [eh, em] = endTime.split(':').map(Number);
  if (sh > 23 || sm > 59 || eh > 23 || em > 59) return false;
  return sh * 60 + sm < eh * 60 + em;
}

async function resolveSemester(userId, semesterId, createIfMissing = false) {
  if (semesterId) {
    const sem = await Semester.findOne({ _id: semesterId, userId });
    if (!sem) {
      throw new AppError('Semester not found or does not belong to your account.', 404);
    }
    return sem;
  }

  let active = await Semester.findOne({ userId, isActive: true });
  if (!active && createIfMissing) {
    const existingCount = await Semester.countDocuments({ userId });
    if (existingCount === 0) {
      const currentYear = new Date().getFullYear();
      active = await Semester.create({
        userId,
        semesterNumber: 1,
        academicYear: `${currentYear}-${currentYear + 1}`,
        isActive: true
      });
    }
  }
  return active;
}

export async function getSchedule(req, res, next) {
  try {
    const { semesterId, dayOfWeek, date } = req.query;
    const semester = await resolveSemester(req.userId, semesterId, false);
    if (!semester) {
      return sendSuccess(res, 200, 'No active semester found', {
        slots: [],
        semester: null
      });
    }

    if (date) {
      if (!isValidCalendarDate(date)) {
        return next(new AppError('Invalid date format. Use YYYY-MM-DD.', 400));
      }
      const daily = await getScheduleForDate(req.userId, semester._id, date);
      return sendSuccess(res, 200, 'Daily schedule fetched successfully', {
        semester,
        ...daily
      });
    }

    const filter = { userId: req.userId, semesterId: semester._id };
    if (dayOfWeek !== undefined) {
      const normalized = normalizeDayOfWeek(dayOfWeek);
      if (!normalized) {
        return next(new AppError('dayOfWeek must be 1..7 or Monday..Sunday.', 400));
      }
      filter.dayOfWeek = normalized;
    }

    const slots = await ScheduleSlot.find(filter)
      .populate('subjectId', 'subjectName subjectCode subjectType')
      .sort({ dayOfWeek: 1, startTime: 1 })
      .lean();

    const formatted = slots.map((slot) => ({
      ...slot,
      classCount: Math.max(slot.classCount || 1, computeClassCountFromTimes(slot.startTime, slot.endTime)),
      subject: slot.subjectId && typeof slot.subjectId === 'object' ? slot.subjectId : null,
      subjectId: slot.subjectId?._id || slot.subjectId
    }));

    return sendSuccess(res, 200, 'Weekly schedule fetched successfully', {
      semester,
      slots: formatted
    });
  } catch (error) {
    return next(error);
  }
}

export async function getTodaySchedule(req, res, next) {
  try {
    const dateStr = req.query.date || getTodayIsoLocal();
    if (!isValidCalendarDate(dateStr)) {
      return next(new AppError('Invalid date format. Use YYYY-MM-DD.', 400));
    }

    const semester = await resolveSemester(req.userId, req.query.semesterId, false);
    if (!semester) {
      const { dayOfWeek, dayName } = (await import('../services/scheduleService.js')).getDayInfoFromIsoDate(dateStr);
      return sendSuccess(res, 200, 'No active semester found', {
        date: dateStr,
        dayOfWeek,
        dayName,
        slots: []
      });
    }

    const daily = await getScheduleForDate(req.userId, semester._id, dateStr);
    return sendSuccess(res, 200, 'Schedule for date fetched successfully', daily);
  } catch (error) {
    return next(error);
  }
}

export async function createScheduleSlot(req, res, next) {
  try {
    const {
      semesterId,
      subjectId,
      dayOfWeek,
      startTime,
      endTime,
      sessionType,
      room,
      faculty
    } = req.body;

    const subject = await Subject.findOne({ _id: subjectId, userId: req.userId });
    if (!subject) {
      return next(new AppError('Subject not found or does not belong to your account.', 404));
    }

    if (semesterId && subject.semesterId.toString() !== semesterId) {
      return next(new AppError('Subject does not belong to the selected semester.', 400));
    }

    const normalizedDay = normalizeDayOfWeek(dayOfWeek);
    if (!normalizedDay) {
      return next(new AppError('Day of week must be 1..7 or Monday..Sunday.', 400));
    }

    if (!isValidTimeRange(startTime, endTime)) {
      return next(new AppError('Start time must be before end time in HH:mm format.', 400));
    }

    const slot = await ScheduleSlot.create({
      userId: req.userId,
      semesterId: subject.semesterId,
      subjectId: subject._id,
      dayOfWeek: normalizedDay,
      dayName: DAY_NAMES[normalizedDay - 1],
      startTime,
      endTime,
      sessionType: sessionType || (subject.subjectType === 'Practical' ? 'Practical' : 'Lecture'),
      classCount: computeClassCountFromTimes(startTime, endTime),
      room: (room || '').trim(),
      faculty: (faculty || '').trim()
    });

    const populated = await ScheduleSlot.findById(slot._id)
      .populate('subjectId', 'subjectName subjectCode subjectType')
      .lean();

    return sendSuccess(res, 201, 'Schedule slot added successfully', {
      slot: {
        ...populated,
        subject: populated.subjectId,
        subjectId: populated.subjectId._id
      }
    });
  } catch (error) {
    return next(error);
  }
}

export async function importSchedule(req, res, next) {
  try {
    const { semesterId, replaceExisting = true, slots } = req.body;

    const semester = await resolveSemester(req.userId, semesterId, true);
    if (!semester) {
      return next(new AppError('Please create an active semester before importing schedule.', 400));
    }

    if (!Array.isArray(slots) || slots.length === 0) {
      return next(new AppError('Provide at least one schedule slot to import.', 400));
    }

    const validatedRows = [];
    for (let i = 0; i < slots.length; i++) {
      const row = slots[i];
      const dayNum = normalizeDayOfWeek(row.dayOfWeek ?? row.day ?? row.dayName);
      if (!dayNum) {
        return next(new AppError(`Row ${i + 1}: invalid day of week.`, 400));
      }
      const startTime = String(row.startTime || '').trim();
      const endTime = String(row.endTime || '').trim();
      if (!isValidTimeRange(startTime, endTime)) {
        return next(new AppError(`Row ${i + 1}: invalid startTime/endTime (${startTime}-${endTime}).`, 400));
      }
      const subjectCode = String(row.subjectCode || '').trim().toUpperCase();
      const subjectName = String(row.subjectName || subjectCode).trim();
      if (!subjectCode || !subjectName) {
        return next(new AppError(`Row ${i + 1}: subjectCode and subjectName are required.`, 400));
      }

      const rawSession = String(row.sessionType || 'Lecture').trim();
      const sessionType = ['Lecture', 'Practical', 'Tutorial'].includes(rawSession)
        ? rawSession
        : 'Lecture';
      const subjectType =
        row.subjectType === 'Practical' || sessionType === 'Practical' ? 'Practical' : 'Theory';

      validatedRows.push({
        dayOfWeek: dayNum,
        dayName: DAY_NAMES[dayNum - 1],
        startTime,
        endTime,
        sessionType,
        subjectCode,
        subjectName,
        subjectType,
        room: String(row.room || '').trim(),
        faculty: String(row.faculty || '').trim()
      });
    }

    if (replaceExisting) {
      await ScheduleSlot.deleteMany({ userId: req.userId, semesterId: semester._id });
    }

    // Ensure matching subjects exist in this semester
    const existingSubjects = await Subject.find({
      userId: req.userId,
      semesterId: semester._id
    }).lean();

    const subjectCache = new Map(
      existingSubjects.map((s) => [`${s.subjectCode}::${s.subjectType}`, s])
    );

    const docsToInsert = [];
    let subjectsCreated = 0;

    for (const row of validatedRows) {
      const key = `${row.subjectCode}::${row.subjectType}`;
      let subject = subjectCache.get(key);
      if (!subject) {
        const createdSubject = await Subject.create({
          userId: req.userId,
          semesterId: semester._id,
          subjectName: row.subjectName,
          subjectCode: row.subjectCode,
          subjectType: row.subjectType
        });
        subject = createdSubject.toJSON();
        subjectCache.set(key, subject);
        subjectsCreated++;
      }

      docsToInsert.push({
        userId: req.userId,
        semesterId: semester._id,
        subjectId: subject._id,
        dayOfWeek: row.dayOfWeek,
        dayName: row.dayName,
        startTime: row.startTime,
        endTime: row.endTime,
        sessionType: row.sessionType,
        classCount: computeClassCountFromTimes(row.startTime, row.endTime),
        room: row.room,
        faculty: row.faculty
      });
    }

    const inserted = await ScheduleSlot.insertMany(docsToInsert);

    return sendSuccess(res, 201, 'Schedule imported successfully', {
      importedCount: inserted.length,
      subjectsCreated,
      semester
    });
  } catch (error) {
    return next(error);
  }
}

export async function updateScheduleSlot(req, res, next) {
  try {
    const { id } = req.params;
    const { subjectId, dayOfWeek, startTime, endTime, sessionType, room, faculty } = req.body;

    const slot = await ScheduleSlot.findOne({ _id: id, userId: req.userId });
    if (!slot) {
      return next(new AppError('Schedule slot not found.', 404));
    }

    if (subjectId !== undefined) {
      const subject = await Subject.findOne({ _id: subjectId, userId: req.userId });
      if (!subject) {
        return next(new AppError('Subject not found.', 404));
      }
      slot.subjectId = subject._id;
      slot.semesterId = subject.semesterId;
    }

    if (dayOfWeek !== undefined) {
      const normalizedDay = normalizeDayOfWeek(dayOfWeek);
      if (!normalizedDay) {
        return next(new AppError('Day of week must be 1..7 or Monday..Sunday.', 400));
      }
      slot.dayOfWeek = normalizedDay;
      slot.dayName = DAY_NAMES[normalizedDay - 1];
    }

    const nextStart = startTime !== undefined ? startTime : slot.startTime;
    const nextEnd = endTime !== undefined ? endTime : slot.endTime;
    if (!isValidTimeRange(nextStart, nextEnd)) {
      return next(new AppError('Start time must be before end time in HH:mm format.', 400));
    }
    slot.startTime = nextStart;
    slot.endTime = nextEnd;
    slot.classCount = computeClassCountFromTimes(nextStart, nextEnd);

    if (sessionType !== undefined) slot.sessionType = sessionType;
    if (room !== undefined) slot.room = room.trim();
    if (faculty !== undefined) slot.faculty = faculty.trim();

    await slot.save();

    return sendSuccess(res, 200, 'Schedule slot updated successfully', {
      slot: slot.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function deleteScheduleSlot(req, res, next) {
  try {
    const { id } = req.params;
    const deleted = await ScheduleSlot.findOneAndDelete({ _id: id, userId: req.userId });
    if (!deleted) {
      return next(new AppError('Schedule slot not found.', 404));
    }
    return sendSuccess(res, 200, 'Schedule slot deleted successfully', {
      deletedSlotId: id
    });
  } catch (error) {
    return next(error);
  }
}
