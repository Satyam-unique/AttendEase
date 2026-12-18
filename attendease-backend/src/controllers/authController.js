import bcrypt from 'bcrypt';
import User from '../models/User.js';
import { signToken } from '../utils/jwt.js';
import { sendSuccess } from '../utils/apiResponse.js';
import { AppError } from '../utils/appError.js';

const SALT_ROUNDS = 12;

export async function register(req, res, next) {
  try {
    const {
      name,
      email,
      studentId,
      password,
      confirmPassword,
      college,
      course,
      attendanceTarget
    } = req.body;

    if (password !== confirmPassword) {
      return next(new AppError('Password and confirm password do not match.', 400));
    }

    const normalizedEmail = email.trim().toLowerCase();
    const trimmedStudentId = studentId.trim();

    const existingEmail = await User.findOne({ email: normalizedEmail });
    if (existingEmail) {
      return next(new AppError('An account with this email already exists.', 409));
    }

    const existingStudentId = await User.findOne({ studentId: trimmedStudentId });
    if (existingStudentId) {
      return next(new AppError('An account with this student ID already exists.', 409));
    }

    const passwordHash = await bcrypt.hash(password, SALT_ROUNDS);

    const userData = {
      name: name.trim(),
      email: normalizedEmail,
      studentId: trimmedStudentId,
      passwordHash,
      college: college.trim(),
      course: course.trim()
    };

    if (attendanceTarget !== undefined) {
      userData.attendanceTarget = Number(attendanceTarget);
    }

    const user = await User.create(userData);
    const token = signToken(user._id);

    return sendSuccess(res, 201, 'Registration successful', {
      token,
      user: user.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function login(req, res, next) {
  try {
    const { identifier, password } = req.body;
    const trimmedIdentifier = identifier.trim();

    const user = await User.findOne({
      $or: [
        { email: trimmedIdentifier.toLowerCase() },
        { studentId: trimmedIdentifier }
      ]
    }).select('+passwordHash');

    if (!user) {
      return next(new AppError('Invalid email/student ID or password.', 401));
    }

    const isPasswordValid = await bcrypt.compare(password, user.passwordHash);
    if (!isPasswordValid) {
      return next(new AppError('Invalid email/student ID or password.', 401));
    }

    const token = signToken(user._id);

    return sendSuccess(res, 200, 'Login successful', {
      token,
      user: user.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function getMe(req, res, next) {
  try {
    return sendSuccess(res, 200, 'Authenticated user fetched successfully', {
      user: req.user.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}
