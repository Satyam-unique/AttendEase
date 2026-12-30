import mongoose from 'mongoose';

export const DAY_NAMES = [
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday'
];

const scheduleSlotSchema = new mongoose.Schema(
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
    dayOfWeek: {
      type: Number,
      required: [true, 'Day of week is required (1=Monday .. 7=Sunday)'],
      min: [1, 'Day of week must be between 1 and 7'],
      max: [7, 'Day of week must be between 1 and 7']
    },
    dayName: {
      type: String,
      enum: DAY_NAMES,
      required: true
    },
    startTime: {
      type: String,
      required: [true, 'Start time is required'],
      match: [/^\d{2}:\d{2}$/, 'Start time must be in HH:mm format']
    },
    endTime: {
      type: String,
      required: [true, 'End time is required'],
      match: [/^\d{2}:\d{2}$/, 'End time must be in HH:mm format']
    },
    sessionType: {
      type: String,
      enum: ['Lecture', 'Practical', 'Tutorial'],
      default: 'Lecture'
    },
    classCount: {
      type: Number,
      default: 1,
      min: 1,
      max: 10
    },
    room: {
      type: String,
      trim: true,
      maxlength: 40,
      default: ''
    },
    faculty: {
      type: String,
      trim: true,
      maxlength: 80,
      default: ''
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

scheduleSlotSchema.index({ userId: 1, semesterId: 1, dayOfWeek: 1, startTime: 1 });

const ScheduleSlot = mongoose.model('ScheduleSlot', scheduleSlotSchema);
export default ScheduleSlot;
