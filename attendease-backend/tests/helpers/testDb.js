import dotenv from 'dotenv';
import mongoose from 'mongoose';

dotenv.config();

export function getTestMongoUri() {
  return process.env.TEST_MONGODB_URI || process.env.MONGODB_URI || '';
}

export async function setupTestDatabase() {
  process.env.NODE_ENV = 'test';
  process.env.JWT_SECRET =
    process.env.JWT_SECRET || 'test_jwt_secret_for_attendease_integration_tests_32chars';
  process.env.JWT_EXPIRES_IN = '1d';

  const uri = getTestMongoUri();
  if (!uri || uri.includes('<username>') || uri.includes('<password>')) {
    throw new Error(
      'MongoDB Atlas URI is not configured. Add MONGODB_URI (or TEST_MONGODB_URI) in attendease-backend/.env before running database integration tests.'
    );
  }

  await mongoose.connect(uri, {
    dbName: 'attendease_test',
    serverSelectionTimeoutMS: 10000
  });
}

export async function clearTestDatabase() {
  if (mongoose.connection.readyState !== 1) return;
  const collections = mongoose.connection.collections;
  for (const key of Object.keys(collections)) {
    await collections[key].deleteMany({});
  }
}

export async function teardownTestDatabase() {
  if (mongoose.connection.readyState !== 0) {
    await mongoose.disconnect();
  }
}
