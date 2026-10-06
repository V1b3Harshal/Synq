import {
  JamRoomState,
  PlaybackState,
  Participant,
  TrackMetadata,
  ClientMessage,
  ServerMessage,
  RoomMode,
} from './types/protocol';

export class JamRoomDurableObject {
  private state: DurableObjectState;
  private roomState: JamRoomState;
  private sessions: Map<WebSocket, { userId: string; role: 'HOST' | 'GUEST' }> = new Map();

  constructor(state: DurableObjectState) {
    this.state = state;
    this.roomState = {
      roomId: '',
      hostId: '',
      mode: 'DEMOCRATIC',
      playback: {
        currentTrack: null,
        isPlaying: false,
        anchorPositionMs: 0,
        anchorTimestampMs: Date.now(),
      },
      queue: [],
      history: [],
      participants: {},
    };

    // Restore state from persistent storage or initialize
    this.state.blockConcurrencyWhile(async () => {
      const stored = await this.state.storage.get<JamRoomState>('room_state');
      if (stored) {
        this.roomState = stored;
      }
    });
  }

  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);

    if (url.pathname.endsWith('/websocket')) {
      const upgradeHeader = request.headers.get('Upgrade');
      if (!upgradeHeader || upgradeHeader.toLowerCase() !== 'websocket') {
        return new Response('Expected WebSocket upgrade', { status: 426 });
      }

      const pair = new WebSocketPair();
      const [clientWs, serverWs] = [pair[0], pair[1]];

      const userId = url.searchParams.get('userId') || crypto.randomUUID();
      const userName = url.searchParams.get('userName') || 'Anonymous';
      const roomId = url.searchParams.get('roomId') || 'UNKNOWN';

      if (!this.roomState.roomId) {
        this.roomState.roomId = roomId;
        this.roomState.hostId = userId; // First participant becomes host
      }

      const role = userId === this.roomState.hostId ? 'HOST' : 'GUEST';

      // Accept socket using Cloudflare WebSocket Hibernation API
      this.state.acceptWebSocket(serverWs);

      const participant: Participant = {
        id: userId,
        name: userName,
        role,
        joinedAt: Date.now(),
      };

      this.roomState.participants[userId] = participant;
      this.sessions.set(serverWs, { userId, role });

      // Send initial state snapshot and notify others
      const initialSnapshot: ServerMessage = {
        type: 'STATE_SNAPSHOT',
        state: this.roomState,
      };
      serverWs.send(JSON.stringify(initialSnapshot));

      this.broadcastExcept(serverWs, {
        type: 'PARTICIPANT_JOINED',
        participant,
      });

      await this.saveState();

      return new Response(null, { status: 101, webSocket: clientWs });
    }

    return new Response('Jam Room Durable Object Active', { status: 200 });
  }

  // Cloudflare WebSocket Hibernation Handler: Received message
  async webSocketMessage(ws: WebSocket, message: string | ArrayBuffer) {
    if (typeof message !== 'string') return;

    const session = this.sessions.get(ws);
    if (!session) return;

    try {
      const data = JSON.parse(message) as ClientMessage;
      await this.handleClientAction(ws, session, data);
    } catch (err) {
      ws.send(JSON.stringify({ type: 'ERROR', code: 'INVALID_JSON', message: 'Malformed packet' }));
    }
  }

  // Cloudflare WebSocket Hibernation Handler: Socket closed
  async webSocketClose(ws: WebSocket, code: number, reason: string, wasClean: boolean) {
    const session = this.sessions.get(ws);
    if (!session) return;

    const { userId } = session;
    delete this.roomState.participants[userId];
    this.sessions.delete(ws);

    this.broadcast({
      type: 'PARTICIPANT_LEFT',
      participantId: userId,
    });

    // If Host leaves, assign host to the next oldest participant
    if (this.roomState.hostId === userId) {
      const remainingUserIds = Object.keys(this.roomState.participants);
      if (remainingUserIds.length > 0) {
        this.roomState.hostId = remainingUserIds[0];
        this.roomState.participants[this.roomState.hostId].role = 'HOST';
        this.broadcast({
          type: 'STATE_SNAPSHOT',
          state: this.roomState,
        });
      }
    }

    await this.saveState();
  }

  // Edge Alarm: Triggered automatically when current track ends
  async alarm() {
    if (this.roomState.queue.length > 0) {
      const nextTrack = this.roomState.queue.shift()!;
      if (this.roomState.playback.currentTrack) {
        this.roomState.history.unshift(this.roomState.playback.currentTrack);
      }

      this.roomState.playback = {
        currentTrack: nextTrack,
        isPlaying: true,
        anchorPositionMs: 0,
        anchorTimestampMs: Date.now(),
      };

      // Set alarm for the next track's finish
      if (nextTrack.durationMs > 0) {
        await this.state.storage.setAlarm(Date.now() + nextTrack.durationMs);
      }

      this.broadcast({
        type: 'PLAYBACK_UPDATE',
        playback: this.roomState.playback,
      });

      this.broadcast({
        type: 'QUEUE_UPDATE',
        queue: this.roomState.queue,
      });

      await this.saveState();
    } else {
      // Queue empty: pause at end
      this.roomState.playback.isPlaying = false;
      this.broadcast({
        type: 'PLAYBACK_UPDATE',
        playback: this.roomState.playback,
      });
      await this.saveState();
    }
  }

  private async handleClientAction(
    ws: WebSocket,
    session: { userId: string; role: 'HOST' | 'GUEST' },
    msg: ClientMessage
  ) {
    const now = Date.now();

    switch (msg.type) {
      case 'PING': {
        const pong: ServerMessage = {
          type: 'PONG',
          clientSendTime: msg.clientSendTime,
          serverReceiveTime: now,
          serverSendTime: Date.now(),
        };
        ws.send(JSON.stringify(pong));
        return;
      }

      case 'PLAY': {
        if (!this.canControlPlayback(session)) return;
        this.roomState.playback.isPlaying = true;
        this.roomState.playback.anchorPositionMs = msg.positionMs;
        this.roomState.playback.anchorTimestampMs = now;

        // Schedule track completion alarm
        this.scheduleTrackAlarm();

        this.broadcast({
          type: 'PLAYBACK_UPDATE',
          playback: this.roomState.playback,
        });
        await this.saveState();
        return;
      }

      case 'PAUSE': {
        if (!this.canControlPlayback(session)) return;
        this.roomState.playback.isPlaying = false;
        this.roomState.playback.anchorPositionMs = msg.positionMs;
        this.roomState.playback.anchorTimestampMs = now;

        // Cancel scheduled alarm while paused
        await this.state.storage.deleteAlarm();

        this.broadcast({
          type: 'PLAYBACK_UPDATE',
          playback: this.roomState.playback,
        });
        await this.saveState();
        return;
      }

      case 'SEEK': {
        if (!this.canControlPlayback(session)) return;
        this.roomState.playback.anchorPositionMs = msg.targetPositionMs;
        this.roomState.playback.anchorTimestampMs = now;

        this.scheduleTrackAlarm();

        this.broadcast({
          type: 'PLAYBACK_UPDATE',
          playback: this.roomState.playback,
        });
        await this.saveState();
        return;
      }

      case 'SKIP': {
        if (!this.canControlPlayback(session)) return;
        await this.alarm(); // Trigger immediate track advance
        return;
      }

      case 'QUEUE_ADD': {
        this.roomState.queue.push(msg.track);

        // If nothing is playing, play immediately
        if (!this.roomState.playback.currentTrack) {
          await this.alarm();
          return;
        }

        this.broadcast({
          type: 'QUEUE_UPDATE',
          queue: this.roomState.queue,
        });
        await this.saveState();
        return;
      }

      case 'QUEUE_REMOVE': {
        this.roomState.queue = this.roomState.queue.filter((t) => t.id !== msg.trackId);
        this.broadcast({
          type: 'QUEUE_UPDATE',
          queue: this.roomState.queue,
        });
        await this.saveState();
        return;
      }

      case 'QUEUE_REORDER': {
        const { fromIndex, toIndex } = msg;
        if (
          fromIndex >= 0 &&
          fromIndex < this.roomState.queue.length &&
          toIndex >= 0 &&
          toIndex < this.roomState.queue.length
        ) {
          const [moved] = this.roomState.queue.splice(fromIndex, 1);
          this.roomState.queue.splice(toIndex, 0, moved);
          this.broadcast({
            type: 'QUEUE_UPDATE',
            queue: this.roomState.queue,
          });
          await this.saveState();
        }
        return;
      }

      case 'SET_MODE': {
        if (session.role !== 'HOST') return;
        this.roomState.mode = msg.mode;
        this.broadcast({
          type: 'STATE_SNAPSHOT',
          state: this.roomState,
        });
        await this.saveState();
        return;
      }
    }
  }

  private canControlPlayback(session: { userId: string; role: 'HOST' | 'GUEST' }): boolean {
    if (this.roomState.mode === 'DEMOCRATIC') return true;
    return session.role === 'HOST';
  }

  private scheduleTrackAlarm() {
    const track = this.roomState.playback.currentTrack;
    if (track && track.durationMs > 0 && this.roomState.playback.isPlaying) {
      const remainingMs = track.durationMs - this.roomState.playback.anchorPositionMs;
      if (remainingMs > 0) {
        this.state.storage.setAlarm(Date.now() + remainingMs);
      }
    }
  }

  private broadcast(msg: ServerMessage) {
    const data = JSON.stringify(msg);
    for (const ws of this.sessions.keys()) {
      try {
        ws.send(data);
      } catch (_) {}
    }
  }

  private broadcastExcept(excludedWs: WebSocket, msg: ServerMessage) {
    const data = JSON.stringify(msg);
    for (const ws of this.sessions.keys()) {
      if (ws !== excludedWs) {
        try {
          ws.send(data);
        } catch (_) {}
      }
    }
  }

  private async saveState() {
    await this.state.storage.put('room_state', this.roomState);
  }
}
