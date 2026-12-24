import app from './src/app.js';
import env, { validateEnv } from './src/config/env.js';
import { ensureDatabaseConnected, disconnectDatabase } from './src/config/db.js';

async function startServer() {
  try {
    validateEnv();

    // Bind HTTP port immediately so Render health checks never hit 502 during DB handshake
    const server = app.listen(env.port, '0.0.0.0', () => {
      console.log(`AttendEase backend listening on port ${env.port} (${env.nodeEnv})`);
    });

    // Prevent Node's 5s default keepAliveTimeout from racing Render's reverse proxy (502 fix)
    server.keepAliveTimeout = 120 * 1000;
    server.headersTimeout = 125 * 1000;

    // Connect to MongoDB Atlas (with retries, keeping process alive cleanly)
    ensureDatabaseConnected(env.mongodbUri)
      .then(() => {
        console.log('Connected to MongoDB Atlas successfully.');
      })
      .catch((err) => {
        console.error('Initial MongoDB Atlas connection failed:', err.message);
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
