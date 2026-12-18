import dotenv from 'dotenv';

dotenv.config();

const env = {
  port: Number(process.env.PORT) || 5000,
  nodeEnv: process.env.NODE_ENV || 'development',
  mongodbUri: process.env.MONGODB_URI || '',
  jwtSecret: process.env.JWT_SECRET || '',
  jwtExpiresIn: process.env.JWT_EXPIRES_IN || '7d',
  corsOrigin: process.env.CORS_ORIGIN || '*'
};

export function validateEnv() {
  const missing = [];
  if (!env.mongodbUri) {
    missing.push('MONGODB_URI');
  }
  if (!env.jwtSecret) {
    missing.push('JWT_SECRET');
  }
  if (missing.length > 0) {
    throw new Error(
      `Missing required environment variables: ${missing.join(', ')}. Copy .env.example to .env and configure your credentials.`
    );
  }
  if (env.jwtSecret.length < 32 && env.nodeEnv === 'production') {
    throw new Error('JWT_SECRET must be at least 32 characters in production.');
  }
}

export default env;
