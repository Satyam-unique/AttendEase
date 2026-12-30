import mongoose from 'mongoose';

const attendanceSchema = new mongoose.Schema(
  {
    userId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: true
    },
    semesterId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'Semester',
      required: true,
      index: true
    },
    subjectId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'Subject',
      required: true,
      index: true
    },
    scheduleSlotId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'ScheduleSlot',
      default: null
    },
    date: {
      type: String,
      required: [true, 'Date is required'],
      match: [/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format']
    },
    classNumber: {
      type: Number,
      required: [true, 'Class number is required'],
      min: [1, 'Class number must be at least 1'],
      validate: {
        validator: Number.isInteger,
        message: 'Class number must be an integer'
      }
    },
    classCount: {
      type: Number,
      default: 1,
      min: [1, 'Class count must be at least 1'],
      max: [10, 'Class count cannot exceed 10']
    },
    status: {
      type: String,
      enum: {
        values: ['Present', 'Absent', 'Cancelled'],
        message: 'Status must be Present, Absent, or Cancelled'
      },
      required: [true, 'Attendance status is required']
    }
  },
  {
    timestamps: true,
    toJSON: {
      transform(_doc, ret) {
        delete ret.__v;
        return ret;
      }
    }
  }
);

// Prevent duplicate attendance entries for the same user, subject, date, and class number
attendanceSchema.index(
  { userId: 1, subjectId: 1, date: 1, classNumber: 1 },
  { unique: true }
);
// Prevent duplicate attendance for the same scheduled timetable slot on the same date
attendanceSchema.index(
  { userId: 1, scheduleSlotId: 1, date: 1 },
  {
    unique: true,
    partialFilterExpression: { scheduleSlotId: { $type: 'objectId' } }
  }
);
attendanceSchema.index({ userId: 1, semesterId: 1, date: -1 });

const Attendance = mongoose.model('Attendance', attendanceSchema);
export default Attendance;
