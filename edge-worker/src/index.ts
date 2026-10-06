import { Hono } from 'hono';
import { cors } from 'hono/cors';
import { JamRoomDurableObject } from './JamRoomDurableObject';

export { JamRoomDurableObject };

type Bindings = {
  JAM_ROOM: DurableObjectNamespace;
  ENVIRONMENT: string;
};

const app = new Hono<{ Bindings: Bindings }>();

app.use('*', cors());

// Health & Status Check
app.get('/', (c) => {
  return c.json({
    status: 'online',
    app: 'Synq Edge Gateway',
    version: '1.0.0',
    protocol: 'WebSocket Hibernation + M3E SDUI',
  });
});

// SNTP Edge Clock Ping (Ultra-low latency edge time calibration)
app.get('/api/v1/time', (c) => {
  return c.json({
    edgeTimestampMs: Date.now(),
  });
});

// Room Creation & Code Generation (Returns 6-character room code)
app.post('/api/v1/rooms/create', async (c) => {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; // No ambiguous 0/O, 1/I
  let roomCode = '';
  for (let i = 0; i < 6; i++) {
    roomCode += chars.charAt(Math.floor(Math.random() * chars.length));
  }

  return c.json({
    roomCode,
    joinUrl: `https://synq.live/join/${roomCode}`,
  });
});

// Real-Time Jam Room WebSocket Upgrade Route
app.get('/api/v1/rooms/:code/ws', async (c) => {
  const roomCode = c.req.param('code').toUpperCase();
  const userId = c.req.query('userId') || crypto.randomUUID();
  const userName = c.req.query('userName') || 'Listener';

  const id = c.env.JAM_ROOM.idFromName(roomCode);
  const stub = c.env.JAM_ROOM.get(id);

  const url = new URL(c.req.raw.url);
  url.pathname = '/websocket';
  url.searchParams.set('userId', userId);
  url.searchParams.set('userName', userName);
  url.searchParams.set('roomId', roomCode);

  return stub.fetch(new Request(url.toString(), c.req.raw));
});

// Hybrid Audio Stream Resolver (Tier 1: 320k / Tier 2: YouTube Fallback)
app.get('/api/v1/stream/resolve', async (c) => {
  const trackId = c.req.query('id');
  const title = c.req.query('title');
  const artist = c.req.query('artist');

  if (!trackId) {
    return c.json({ error: 'Missing trackId' }, 400);
  }

  // Resolver responds with Tier metadata and direct CDN stream URL
  return c.json({
    trackId,
    resolvedTier: 'TIER_1_320K',
    format: 'AAC_320KBPS',
    // In production, decrypted JioSaavn or InnerTube stream URL is returned here
    streamUrl: `https://edge-stream.synq.live/v1/audio/${trackId}`,
    expiresAt: Date.now() + 3600000,
  });
});

// Server-Driven UI (SDUI) Home Screen Feed
app.get('/api/v1/feed/home', (c) => {
  return c.json({
    sections: [
      {
        id: 'quick_picks',
        title: 'Quick picks',
        type: 'CAROUSEL_COMPACT',
        items: [],
      },
      {
        id: 'trending_now',
        title: 'Trending now',
        type: 'GRID_HERO',
        items: [],
      },
      {
        id: 'collaborative_jams',
        title: 'Active Jam Rooms',
        type: 'BANNER_ACTION',
        action: 'JOIN_JAM',
      },
    ],
  });
});

export default app;
