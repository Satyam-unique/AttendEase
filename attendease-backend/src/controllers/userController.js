import User from '../models/User.js';
import { sendSuccess } from '../utils/apiResponse.js';
import { AppError } from '../utils/appError.js';

export async function getProfile(req, res, next) {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return next(new AppError('User profile not found.', 404));
    }
    return sendSuccess(res, 200, 'Profile fetched successfully', {
      user: user.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}

export async function updateProfile(req, res, next) {
  try {
    const allowedUpdates = {};
    const { name, college, course, attendanceTarget } = req.body;

    if (name !== undefined) allowedUpdates.name = name.trim();
    if (college !== undefined) allowedUpdates.college = college.trim();
    if (course !== undefined) allowedUpdates.course = course.trim();
    if (attendanceTarget !== undefined) {
      allowedUpdates.attendanceTarget = Number(attendanceTarget);
    }

    if (Object.keys(allowedUpdates).length === 0) {
      return next(new AppError('No valid profile fields provided for update.', 400));
    }

    const updatedUser = await User.findByIdAndUpdate(
      req.userId,
      { $set: allowedUpdates },
      { new: true, runValidators: true }
    );

    if (!updatedUser) {
      return next(new AppError('User profile not found.', 404));
    }

    return sendSuccess(res, 200, 'Profile updated successfully', {
      user: updatedUser.toJSON()
    });
  } catch (error) {
    return next(error);
  }
}
