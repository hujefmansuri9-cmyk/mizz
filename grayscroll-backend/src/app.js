import express from 'express';
import cors from 'cors';
import { Store } from './db.js';
import { createAuthRouter } from './routes/auth.js';
import { createSyncRouter } from './routes/sync.js';
import { createDashboardRouter } from './routes/dashboard.js';

export function createApp({ dbPath } = {}) {
  const app = express();
  const store = new Store(dbPath);

  app.use(cors({ origin: true, credentials: true }));
  app.use(express.json());

  app.get('/health', (_req, res) => {
    res.json({ status: 'ok', service: 'grayscroll-backend' });
  });

  app.use('/api/auth', createAuthRouter(store));
  app.use('/api/sync', createSyncRouter(store));
  app.use('/api/dashboard', createDashboardRouter(store));

  return { app, store };
}
