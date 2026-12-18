import app from './src/app.js';
import env, { validateEnv } from './src/config/env.js';
import { connectDatabase, disconnectDatabase } from './src/config/db.js';

async function startServer() {
  try {
    validateEnv();
    await connectDatabase(env.mongodbUri);
    console.log('Connected to MongoDB Atlas successfully.');

    const server = app.listen(env.port, () => {
      console.log(`AttendEase backend listening on port ${env.port} (${env.nodeEnv})`);
    });

    const shutdown = async (signal) => {
      console.log(`Received ${signal}. Shutting down gracefully...`);
      server.close(async () => {
        await disconnectDatabase();
        process.exit(0);
      });
    };

    process.on('SIGINT', () => shutdown('SIGINT'));
    process.on('SIGTERM', () => shutdown('SIGTERM'));
  } catch (error) {
    console.error('Failed to start AttendEase backend:', error.message);
    process.exit(1);
  }
}

startServer();
