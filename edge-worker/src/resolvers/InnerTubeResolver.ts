/**
 * YouTube Music InnerTube Edge Client (WEB_REMIX Engine)
 * Runs on Cloudflare Workers without external dependencies.
 * Parses Search, FEmusic_home feeds into SDUI Section schemas,
 * and extracts direct playback audio streams.
 */

export interface InnerTubeTrack {
  id: string;
  title: string;
  artist: string;
  album?: string;
  durationSeconds: number;
  durationText?: string;
  artworkUrl: string;
}

export interface SduiFeedSection {
  id: string;
  title: string;
  subtitle?: string;
  layout: 'CAROUSEL' | 'GRID' | 'LIST';
  items: InnerTubeTrack[];
}

export interface StreamResolution {
  streamUrl: string;
  format: string;
  bitrateKbps: number;
  mimeType: string;
  expiresAt: number;
}

const INNERTUBE_BASE_URL = 'https://music.youtube.com/youtubei/v1';

export class InnerTubeResolver {
  private static getWebRemixContext() {
    return {
      client: {
        clientName: 'WEB_REMIX',
        clientVersion: '1.20240101.01.00',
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
      context: this.getWebRemixContext(),
      query,
      params: 'Eg-KAQwIARAAGAAgACgAMABqChAMEAMQBBAFEAg%3D', // Songs filter
    };

    try {
      const res = await fetch(`${INNERTUBE_BASE_URL}/search`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36',
        },
        body: JSON.stringify(payload),
      });

      if (!res.ok) return [];

      const data = await res.json() as any;
      const tracks: InnerTubeTrack[] = [];

      const sections = data.contents?.tabbedSearchResultsRenderer?.tabs?.[0]?.tabRenderer?.content?.sectionListRenderer?.contents || [];
      for (const sec of sections) {
        const shelf = sec.musicShelfRenderer;
        if (!shelf?.contents) continue;

        for (const item of shelf.contents) {
          const renderer = item.musicResponsiveListItemRenderer;
          if (!renderer) continue;

          const titleRuns = renderer.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs;
          const title = titleRuns?.[0]?.text || 'Unknown Title';
          const videoId = titleRuns?.[0]?.navigationEndpoint?.watchEndpoint?.videoId || renderer.playlistItemData?.videoId;

          if (!videoId) continue;

          const metaRuns = renderer.flexColumns?.[1]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs || [];
          const artist = metaRuns[0]?.text || 'Unknown Artist';
          const album = metaRuns.length > 2 ? metaRuns[2]?.text : undefined;
          const durationText = metaRuns.length > 0 ? metaRuns[metaRuns.length - 1]?.text : '';

          // Extract best thumbnail
          const thumbnails = renderer.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails || [];
          const artworkUrl = thumbnails.length > 0 ? thumbnails[thumbnails.length - 1].url : `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;

          tracks.push({
            id: videoId,
            title,
            artist,
            album,
            durationSeconds: this.parseDurationSeconds(durationText),
            durationText,
            artworkUrl,
          });
        }
      }

      return tracks;
    } catch (err) {
      console.error('InnerTube search error:', err);
      return [];
    }
  }

  /**
   * Fetch Home Feed converted to SDUI Sections
   * Uses real InnerTube search categories to guarantee playable individual tracks
   */
  static async getHomeFeed(): Promise<SduiFeedSection[]> {
    const categories = [
      { id: 'quick_picks', title: 'Quick picks', query: 'Top Global Pop Hits 2024' },
      { id: 'trending_now', title: 'Trending now', query: 'Billboard Hot 100 Hits' },
      { id: 'chill_vibes', title: 'Late Night Chill & Lo-Fi', query: 'Chill Lo-Fi Hip Hop Beats' },
      { id: 'workout_energy', title: 'Energy Booster', query: 'High Energy Electronic Dance Hits' },
    ];

    try {
      const results = await Promise.all(
        categories.map(async (cat) => {
          const items = await this.search(cat.query);
          return {
            id: cat.id,
            title: cat.title,
            layout: 'CAROUSEL' as const,
            items: items.slice(0, 8),
          };
        })
      );

      return results.filter((s) => s.items.length > 0);
    } catch (err) {
      console.error('InnerTube getHomeFeed error:', err);
      return [];
    }
  }

  /**
   * Resolve Direct Playback Audio Stream URL using Android VR / TV Player client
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
      playbackContext: {
        contentPlaybackContext: {
          html5Preference: 'HTML5_PREF_WANTS',
        },
      },
    };

    try {
      const res = await fetch(`${INNERTUBE_BASE_URL}/player`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'User-Agent': 'Mozilla/5.0 (Linux; Android 14)',
        },
        body: JSON.stringify(payload),
      });

      if (!res.ok) return null;

      const data = await res.json() as any;
      const formats = data.streamingData?.adaptiveFormats || [];

      // Find itag 251 (Opus ~160kbps) or 140 (AAC 128kbps)
      const audioFormat = formats.find((f: any) => f.itag === 251 && f.url) ||
                          formats.find((f: any) => f.itag === 140 && f.url) ||
                          formats.find((f: any) => f.mimeType?.includes('audio') && f.url);

      if (audioFormat?.url) {
        return {
          streamUrl: audioFormat.url,
          format: audioFormat.itag === 251 ? 'OPUS' : 'AAC',
          bitrateKbps: Math.round((audioFormat.bitrate || 160000) / 1000),
          mimeType: audioFormat.mimeType || 'audio/webm',
          expiresAt: Date.now() + 6 * 3600 * 1000,
        };
      }

      return null;
    } catch (err) {
      console.error('InnerTube resolveAudioStream error:', err);
      return null;
    }
  }

  /**
   * Fetch Synced Karaoke LRC Lyrics from LRCLIB
   */
  static async getLyrics(title: string, artist: string): Promise<{ syncedLyrics?: string; plainLyrics?: string } | null> {
    try {
      const query = new URLSearchParams({
        track_name: title,
        artist_name: artist,
      });

      const res = await fetch(`https://lrclib.net/api/get?${query.toString()}`, {
        headers: { 'User-Agent': 'SynqMusic/1.0 (https://synq.live)' },
      });

      if (!res.ok) return null;

      const data = await res.json() as any;
      return {
        syncedLyrics: data.syncedLyrics || undefined,
        plainLyrics: data.plainLyrics || undefined,
      };
    } catch {
      return null;
    }
  }

  private static parseDurationSeconds(text?: string): number {
    if (!text) return 0;
    const parts = text.split(':').map(Number);
    if (parts.length === 2 && !isNaN(parts[0]) && !isNaN(parts[1])) {
      return parts[0] * 60 + parts[1];
    } else if (parts.length === 3 && !isNaN(parts[0]) && !isNaN(parts[1]) && !isNaN(parts[2])) {
      return parts[0] * 3600 + parts[1] * 60 + parts[2];
    }
    return 0;
  }
}
