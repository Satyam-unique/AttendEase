import mongoose from 'mongoose';

let connectionPromise = null;

export async function connectDatabase(uri, retries = 3) {
  if (!uri) {
    throw new Error('MONGODB_URI is not configured.');
  }

  if (mongoose.connection.readyState === 1) {
    return mongoose.connection;
  }

  mongoose.set('strictQuery', true);

  let lastError;
  for (let attempt = 1; attempt <= retries; attempt++) {
    try {
      const connection = await mongoose.connect(uri, {
        serverSelectionTimeoutMS: 15000
      });
      return connection;
    } catch (err) {
      lastError = err;
      console.error(`MongoDB connection attempt ${attempt}/${retries} failed:`, err.message);
      if (attempt < retries) {
        await new Promise((resolve) => setTimeout(resolve, 2000 * attempt));
      }
    }
  }
  throw lastError;
}

export function ensureDatabaseConnected(uri) {
  if (mongoose.connection.readyState === 1) {
    return Promise.resolve(mongoose.connection);
  }
  if (!connectionPromise) {
    connectionPromise = connectDatabase(uri, 3).finally(() => {
      connectionPromise = null;
    });
  }
  return connectionPromise;
}

export async function disconnectDatabase() {
  if (mongoose.connection.readyState !== 0) {
    await mongoose.disconnect();
  }
}
