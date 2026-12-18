import mongoose from 'mongoose';

const userSchema = new mongoose.Schema(
  {
    name: {
      type: String,
      required: [true, 'Full name is required'],
      trim: true,
      minlength: [2, 'Name must be at least 2 characters'],
      maxlength: [100, 'Name must not exceed 100 characters']
    },
    email: {
      type: String,
      required: [true, 'Email address is required'],
      unique: true,
      lowercase: true,
      trim: true,
      match: [/^\S+@\S+\.\S+$/, 'Please enter a valid email address']
    },
    studentId: {
      type: String,
      required: [true, 'Student ID is required'],
      unique: true,
      trim: true,
      minlength: [2, 'Student ID must be at least 2 characters'],
      maxlength: [50, 'Student ID must not exceed 50 characters']
    },
    passwordHash: {
      type: String,
      required: [true, 'Password hash is required'],
      select: false
    },
    college: {
      type: String,
      required: [true, 'College name is required'],
      trim: true,
      minlength: [2, 'College name must be at least 2 characters'],
      maxlength: [150, 'College name must not exceed 150 characters']
    },
    course: {
      type: String,
      required: [true, 'Course / Branch is required'],
      trim: true,
      minlength: [2, 'Course must be at least 2 characters'],
      maxlength: [120, 'Course must not exceed 120 characters']
    },
    attendanceTarget: {
      type: Number,
      default: 75,
      min: [1, 'Attendance target must be at least 1%'],
      max: [100, 'Attendance target cannot exceed 100%']
    }
  },
  {
    timestamps: true,
    toJSON: {
      transform(_doc, ret) {
        delete ret.passwordHash;
        delete ret.__v;
        return ret;
      }
    },
    toObject: {
      transform(_doc, ret) {
        delete ret.passwordHash;
        delete ret.__v;
        return ret;
      }
    }
  }
);

const User = mongoose.model('User', userSchema);
export default User;
