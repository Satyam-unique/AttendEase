import mongoose from 'mongoose';

const subjectSchema = new mongoose.Schema(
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
    subjectName: {
      type: String,
      required: [true, 'Subject name is required'],
      trim: true,
      minlength: [1, 'Subject name is required'],
      maxlength: [120, 'Subject name must not exceed 120 characters']
    },
    subjectCode: {
      type: String,
      required: [true, 'Subject code is required'],
      trim: true,
      uppercase: true,
      minlength: [1, 'Subject code is required'],
      maxlength: [30, 'Subject code must not exceed 30 characters']
    },
    subjectType: {
      type: String,
      enum: {
        values: ['Theory', 'Practical'],
        message: 'Subject type must be Theory or Practical'
      },
      required: true,
      default: 'Theory'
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

subjectSchema.index(
  { userId: 1, semesterId: 1, subjectCode: 1, subjectType: 1 },
  { unique: true }
);

const Subject = mongoose.model('Subject', subjectSchema);
export default Subject;
