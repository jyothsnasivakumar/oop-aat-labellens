import express from 'express';
import cors from 'cors';
import apiRouter from './routes/api';

// Express app with every endpoint mounted under /api
export function createApp() {
  const app = express();
  app.use(cors());
  // Larger limit so label photos can be sent when adding a product
  app.use(express.json({ limit: '10mb' }));
  app.use('/api', apiRouter);
  return app;
}
