/**
 * YouTube Music InnerTube Edge Client
 * Runs on Cloudflare Workers without dependencies.
 * Resolves search, artist radios (/next automix), and direct media streams.
 */

export interface InnerTubeTrack {
  id: string;
  title: string;
  artist: string;
  album?: string;
  durationSeconds: number;
  artworkUrl: string;
}

export interface StreamResolution {
  streamUrl: string;
  format: string;
  bitrateKbps: number;
  mimeType: string;
  expiresAt: number;
}

const INNERTUBE_API_KEY = 'AIzaSyAO_FJ2SlqU8Q4VhANkdGBvfXA6cS4u8I'; // Standard Android public InnerTube client key
const INNERTUBE_BASE_URL = 'https://music.youtube.com/youtubei/v1';

export class InnerTubeResolver {
  private static getClientContext() {
    return {
      client: {
        clientName: 'ANDROID_MUSIC',
        clientVersion: '6.43.52',
        androidSdkVersion: 34,
        hl: 'en',
        gl: 'US',
      },
    };
  }

  /**
   * Search YouTube Music catalog
   */
  static async search(query: string): Promise<InnerTubeTrack[]> {
    const payload = {
      context: this.getClientContext(),
      query,
      params: 'Eg-KAQwIARAAGAAgACgAMABqChAMEAMQBBAFEAg%3D', // Songs filter token
    };

    const res = await fetch(`${INNERTUBE_BASE_URL}/search?key=${INNERTUBE_API_KEY}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'User-Agent': 'com.google.android.apps.youtube.music/6.43.52 (Linux; U; Android 14)',
      },
      body: JSON.stringify(payload),
    });

    if (!res.ok) return [];

    const data = await res.json() as any;
    const tracks: InnerTubeTrack[] = [];

    try {
      const contents =
        data?.contents?.tabbedSearchResultsRenderer?.tabs?.[0]?.tabRenderer?.content
          ?.sectionListRenderer?.contents?.[0]?.musicShelfRenderer?.contents || [];

      for (const item of contents) {
        const itemData = item.musicResponsiveListItemRenderer;
        if (!itemData) continue;

        const videoId =
          itemData.playlistItemData?.videoId ||
          itemData.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer
            ?.playNavigationEndpoint?.watchEndpoint?.videoId;

        if (!videoId) continue;

        const title = itemData.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer
          ?.title?.runs?.[0]?.text || 'Unknown Title';

        const artist = itemData.flexColumns?.[1]?.musicResponsiveListItemFlexColumnRenderer
          ?.title?.runs?.[0]?.text || 'Unknown Artist';

        const thumbnails = itemData.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails || [];
        const artworkUrl = thumbnails.length > 0 ? thumbnails[thumbnails.length - 1].url : '';

        tracks.push({
          id: videoId,
          title,
          artist,
          durationSeconds: 0,
          artworkUrl,
        });
      }
    } catch (_) {
      // Fallback on structural change
    }

    return tracks;
  }

  /**
   * Fetch Next / Radio Automix for a track (replicates Google's recommendations)
   */
  static async getRadioAutomix(videoId: string): Promise<InnerTubeTrack[]> {
    const payload = {
      context: this.getClientContext(),
      videoId,
      params: 'wAEB', // YouTube continuous radio playlist token
    };

    const res = await fetch(`${INNERTUBE_BASE_URL}/next?key=${INNERTUBE_API_KEY}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'User-Agent': 'com.google.android.apps.youtube.music/6.43.52 (Linux; U; Android 14)',
      },
      body: JSON.stringify(payload),
    });

    if (!res.ok) return [];

    const data = await res.json() as any;
    const tracks: InnerTubeTrack[] = [];

    try {
      const playlist =
        data?.contents?.singleColumnMusicWatchNextResultsRenderer?.tabbedRenderer
          ?.watchNextTabbedResultsRenderer?.tabs?.[0]?.tabRenderer?.content
          ?.musicQueueRenderer?.content?.playlistPanelRenderer?.contents || [];

      for (const item of playlist) {
        const itemData = item.playlistPanelVideoRenderer;
        if (!itemData || !itemData.videoId) continue;

        const title = itemData.title?.runs?.[0]?.text || 'Unknown Title';
        const artist = itemData.longBylineText?.runs?.[0]?.text || 'Unknown Artist';
        const thumbnails = itemData.thumbnail?.thumbnails || [];
        const artworkUrl = thumbnails.length > 0 ? thumbnails[thumbnails.length - 1].url : '';

        tracks.push({
          id: itemData.videoId,
          title,
          artist,
          durationSeconds: 0,
          artworkUrl,
        });
      }
    } catch (_) {}

    return tracks;
  }

  /**
   * Resolve direct audio stream for a track (Opus itag 251 / AAC itag 140)
   */
  static async resolveAudioStream(videoId: string): Promise<StreamResolution | null> {
    const payload = {
      context: {
        client: {
          clientName: 'ANDROID_TESTSUITE',
          clientVersion: '1.9',
          androidSdkVersion: 34,
          hl: 'en',
          gl: 'US',
        },
      },
      videoId,
    };

    const res = await fetch(`${INNERTUBE_BASE_URL}/player?key=${INNERTUBE_API_KEY}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'User-Agent': 'com.google.android.apps.youtube.music/6.43.52 (Linux; U; Android 14)',
      },
      body: JSON.stringify(payload),
    });

    if (!res.ok) return null;

    const data = await res.json() as any;
    const formats = data?.streamingData?.adaptiveFormats || [];

    // Filter audio formats, preferring Opus (itag 251) then AAC (itag 140)
    const audioFormats = formats.filter((f: any) => f.mimeType && f.mimeType.startsWith('audio/'));
    audioFormats.sort((a: any, b: any) => (b.bitrate || 0) - (a.bitrate || 0));

    if (audioFormats.length === 0) return null;

    const bestFormat = audioFormats[0];
    const streamUrl = bestFormat.url || '';

    if (!streamUrl) return null;

    return {
      streamUrl,
      format: bestFormat.mimeType.includes('opus') ? 'OPUS' : 'AAC',
      bitrateKbps: Math.round((bestFormat.bitrate || 160000) / 1000),
      mimeType: bestFormat.mimeType,
      expiresAt: Date.now() + 21600000, // 6 hours typical YouTube URL expiry
    };
  }
}
