import { Hono } from 'hono';
import { cors } from 'hono/cors';
import { JamRoomDurableObject } from './JamRoomDurableObject';
import { InnerTubeResolver } from './resolvers/InnerTubeResolver';
import { HighFidelityResolver } from './resolvers/HighFidelityResolver';
import { GoogleAuthVerifier } from './auth/GoogleAuthVerifier';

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

// Search Catalog (InnerTube)
app.get('/api/v1/search', async (c) => {
  const query = c.req.query('q');
  if (!query) return c.json({ tracks: [] });

  const tracks = await InnerTubeResolver.search(query);
  return c.json({ tracks });
});

// Algorithmic Radio / Recommendations for a Track
app.get('/api/v1/radio/:trackId', async (c) => {
  const trackId = c.req.param('trackId');
  const tracks = await InnerTubeResolver.getRadioAutomix(trackId);
  return c.json({ tracks });
});

// Hybrid Audio Stream Resolver (Tier 1: 320k / Tier 2: YouTube Fallback)
app.get('/api/v1/stream/resolve', async (c) => {
  const trackId = c.req.query('id');
  const title = c.req.query('title') || '';
  const artist = c.req.query('artist') || '';

  if (!trackId) {
    return c.json({ error: 'Missing trackId' }, 400);
  }

  // Tier 1: Attempt 320 kbps High-Fidelity Match if title and artist are supplied
  if (title && artist) {
    const hifiMatch = await HighFidelityResolver.resolveMatch(title, artist);
    if (hifiMatch) {
      return c.json({
        trackId,
        tier: 'TIER_1_320K',
        ...hifiMatch,
      });
    }
  }

  // Tier 2: YouTube InnerTube Opus Fallback
  const ytMatch = await InnerTubeResolver.resolveAudioStream(trackId);
  if (ytMatch) {
    return c.json({
      trackId,
      tier: 'TIER_2_OPUS_160K',
      ...ytMatch,
    });
  }

  return c.json({ error: 'Audio stream resolution failed' }, 404);
});

// One-Tap Google Auth Verification
app.post('/api/v1/auth/google', async (c) => {
  const body = await c.req.json() as { idToken?: string };
  if (!body.idToken) {
    return c.json({ error: 'Missing idToken' }, 400);
  }

  const user = await GoogleAuthVerifier.verifyIdToken(body.idToken);
  if (!user) {
    return c.json({ error: 'Invalid Google idToken' }, 401);
  }

  return c.json({
    status: 'authenticated',
    user,
    sessionToken: crypto.randomUUID(),
  });
});

// Server-Driven UI (SDUI) Home Screen Feed
app.get('/api/v1/feed/home', async (c) => {
  const sections = await InnerTubeResolver.getHomeFeed();
  return c.json({ sections });
});

// Synced Karaoke Lyrics Endpoint (LRCLIB Integration)
app.get('/api/v1/lyrics', async (c) => {
  const title = c.req.query('title') || '';
  const artist = c.req.query('artist') || '';
  if (!title) return c.json({ error: 'Missing title' }, 400);

  const lyrics = await InnerTubeResolver.getLyrics(title, artist);
  if (!lyrics) return c.json({ error: 'Lyrics not found' }, 404);
  return c.json(lyrics);
});

export default app;
