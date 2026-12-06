// Starts the LabelLens API server (npm run dev / npm start). The JavaFX client in javafx-client/ connects to it.
import 'dotenv/config'; // load .env before any module reads process.env
import { connectDB } from './db';
import { createApp } from './app';

async function startServer() {
  // MongoDB, or the in-memory store if MONGODB_URI is missing / unreachable
  await connectDB();

  const PORT = parseInt(process.env.PORT || '3000', 10);
  createApp().listen(PORT, '0.0.0.0', () => {
    console.log(`[LabelLens] API running at http://localhost:${PORT}/api`);
  });
}

startServer().catch((err) => {
  console.error('[LabelLens] Failed to start server:', err);
  process.exit(1);
});
