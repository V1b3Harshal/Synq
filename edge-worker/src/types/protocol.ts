export type RoomRole = 'HOST' | 'GUEST';

export type RoomMode = 'DEMOCRATIC' | 'HOST_CONTROLLED';

export interface Participant {
  id: string;
  name: string;
  avatarUrl?: string;
  role: RoomRole;
  joinedAt: number;
}

export interface TrackMetadata {
  id: string;
  title: string;
  artist: string;
  album?: string;
  artworkUrl: string;
  durationMs: number;
  addedByUserId: string;
  addedByUserName: string;
}

export interface PlaybackState {
  currentTrack: TrackMetadata | null;
  isPlaying: boolean;
  anchorPositionMs: number;
  anchorTimestampMs: number; // Server epoch millisecond when state transitioned
}

export interface JamRoomState {
  roomId: string;
  hostId: string;
  mode: RoomMode;
  playback: PlaybackState;
  queue: TrackMetadata[];
  history: TrackMetadata[];
  participants: Record<string, Participant>;
}

// Client -> Edge Messages
export type ClientMessage =
  | { type: 'PING'; clientSendTime: number }
  | { type: 'PLAY'; positionMs: number }
  | { type: 'PAUSE'; positionMs: number }
  | { type: 'SEEK'; targetPositionMs: number }
  | { type: 'SKIP' }
  | { type: 'PREVIOUS' }
  | { type: 'QUEUE_ADD'; track: TrackMetadata }
  | { type: 'QUEUE_REMOVE'; trackId: string }
  | { type: 'QUEUE_REORDER'; fromIndex: number; toIndex: number }
  | { type: 'SET_MODE'; mode: RoomMode };

// Edge -> Client Broadcast Messages
export type ServerMessage =
  | { type: 'PONG'; clientSendTime: number; serverReceiveTime: number; serverSendTime: number }
  | { type: 'STATE_SNAPSHOT'; state: JamRoomState }
  | { type: 'PLAYBACK_UPDATE'; playback: PlaybackState }
  | { type: 'QUEUE_UPDATE'; queue: TrackMetadata[] }
  | { type: 'PARTICIPANT_JOINED'; participant: Participant }
  | { type: 'PARTICIPANT_LEFT'; participantId: string }
  | { type: 'ERROR'; code: string; message: string };
