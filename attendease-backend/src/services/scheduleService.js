import ScheduleSlot, { DAY_NAMES } from '../models/ScheduleSlot.js';
import Attendance from '../models/Attendance.js';

export function getDayInfoFromIsoDate(dateStr) {
  const [year, month, day] = dateStr.split('-').map(Number);
  const utcDate = new Date(Date.UTC(year, month - 1, day));
  const jsDay = utcDate.getUTCDay(); // 0=Sunday .. 6=Saturday
  const dayOfWeek = jsDay === 0 ? 7 : jsDay; // 1=Monday .. 7=Sunday
  return {
    dayOfWeek,
    dayName: DAY_NAMES[dayOfWeek - 1]
  };
}

export function getTodayIsoLocal() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export async function getScheduleForDate(userId, semesterId, dateStr) {
  const { dayOfWeek, dayName } = getDayInfoFromIsoDate(dateStr);

  const slots = await ScheduleSlot.find({
    userId,
    semesterId,
    dayOfWeek
  })
    .populate('subjectId', 'subjectName subjectCode subjectType')
    .sort({ startTime: 1 })
    .lean();

  if (slots.length === 0) {
    return {
      date: dateStr,
      dayOfWeek,
      dayName,
      slots: []
    };
  }

  const slotIds = slots.map((s) => s._id);
  const attendanceRecords = await Attendance.find({
    userId,
    semesterId,
    date: dateStr,
    scheduleSlotId: { $in: slotIds }
  }).lean();

  const recordBySlot = new Map(
    attendanceRecords.map((rec) => [rec.scheduleSlotId.toString(), rec])
  );

  const enrichedSlots = slots.map((slot) => {
    const subjectObj =
      slot.subjectId && typeof slot.subjectId === 'object' ? slot.subjectId : null;
    const record = recordBySlot.get(slot._id.toString()) || null;

    return {
      _id: slot._id,
      userId: slot.userId,
      semesterId: slot.semesterId,
      subjectId: subjectObj ? subjectObj._id : slot.subjectId,
      subject: subjectObj,
      dayOfWeek: slot.dayOfWeek,
      dayName: slot.dayName,
      startTime: slot.startTime,
      endTime: slot.endTime,
      sessionType: slot.sessionType,
      room: slot.room,
      faculty: slot.faculty,
      isMarked: record !== null,
      markedStatus: record ? record.status : null,
      attendanceRecordId: record ? record._id : null
    };
  });

  return {
    date: dateStr,
    dayOfWeek,
    dayName,
    slots: enrichedSlots
  };
}
