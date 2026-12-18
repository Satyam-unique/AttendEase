import mongoose from 'mongoose';

const semesterSchema = new mongoose.Schema(
  {
    userId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: true
    },
    semesterNumber: {
      type: Number,
      required: [true, 'Semester number is required'],
      min: [1, 'Semester number must be at least 1'],
      max: [20, 'Semester number cannot exceed 20']
    },
    academicYear: {
      type: String,
      required: [true, 'Academic year is required'],
      trim: true,
      maxlength: [30, 'Academic year must not exceed 30 characters']
    },
    isActive: {
      type: Boolean,
      default: false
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

semesterSchema.index({ userId: 1, semesterNumber: 1, academicYear: 1 }, { unique: true });
semesterSchema.index(
  { userId: 1 },
  {
    unique: true,
    partialFilterExpression: { isActive: true }
  }
);

const Semester = mongoose.model('Semester', semesterSchema);
export default Semester;
