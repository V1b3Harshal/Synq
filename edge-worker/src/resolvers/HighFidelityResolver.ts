/**
 * Tier 1 High-Fidelity Audio Stream Resolver (320 kbps AAC/MP3)
 * Decrypts encrypted media payloads on Cloudflare Workers without native C/JNI dependencies.
 */

import { StreamResolution } from './InnerTubeResolver';
import { decrypt3DES_ECB } from './des';

export class HighFidelityResolver {
  private static JIOSAAVN_API = 'https://www.jiosaavn.com/api.php';

  /**
   * Search for a 320 kbps track match by title and artist
   */
  static async resolveMatch(title: string, artist: string): Promise<StreamResolution | null> {
    try {
      const cleanTitle = title.replace(/\(.*?\)|\[.*?\]/g, '').trim();
      const cleanArtist = artist.replace(/\(.*?\)|\[.*?\]/g, '').trim();
      const query = encodeURIComponent(`${cleanTitle} ${cleanArtist}`);
      const searchUrl = `${this.JIOSAAVN_API}?__call=autocomplete.get&_format=json&_marker=0&cc=in&includeMetaTags=1&query=${query}`;

      const res = await fetch(searchUrl, {
        headers: {
          'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36',
          'Accept': 'application/json'
        },
      });

      if (!res.ok) return null;
      const data = await res.json() as any;
      const songMatches = data?.songs?.data || [];

      if (songMatches.length === 0) {
        // Fallback search with title only
        const titleQuery = encodeURIComponent(cleanTitle);
        const titleRes = await fetch(`${this.JIOSAAVN_API}?__call=autocomplete.get&_format=json&_marker=0&cc=in&includeMetaTags=1&query=${titleQuery}`, {
          headers: { 'User-Agent': 'Mozilla/5.0' }
        });
        if (!titleRes.ok) return null;
        const titleData = await titleRes.json() as any;
        const titleMatches = titleData?.songs?.data || [];
        if (titleMatches.length === 0) return null;
        return this.fetchSongDetails(titleMatches[0].id);
      }

      const bestSong = songMatches[0];
      return this.fetchSongDetails(bestSong.id);
    } catch (e) {
      console.error('[HighFidelityResolver] Match error:', e);
      return null;
    }
  }

  private static async fetchSongDetails(songId: string): Promise<StreamResolution | null> {
    try {
      const detailsUrl = `${this.JIOSAAVN_API}?__call=song.getDetails&pids=${songId}&_format=json&_marker=0&ctx=android`;
      const detailsRes = await fetch(detailsUrl, {
        headers: { 'User-Agent': 'Mozilla/5.0' },
      });

      if (!detailsRes.ok) return null;
      const detailsData = await detailsRes.json() as any;
      const songObj = detailsData[songId];

      if (!songObj || !songObj.encrypted_media_url) return null;

      const rawStreamUrl = decrypt3DES_ECB(songObj.encrypted_media_url);
      if (!rawStreamUrl || !rawStreamUrl.startsWith('http')) return null;

      // Upgrade quality to 320 kbps
      const highResUrl = rawStreamUrl
        .replace(/_96\.mp4|_160\.mp4/, '_320.mp4')
        .replace(/_96\.aac|_160\.aac/, '_320.aac');

      return {
        trackId: songId,
        tier: 'TIER_1_320K',
        streamUrl: highResUrl,
        format: 'AAC_320KBPS',
        bitrateKbps: 320,
        mimeType: 'audio/mp4',
        expiresAt: Date.now() + 24 * 3600 * 1000,
      };
    } catch (e) {
      console.error('[HighFidelityResolver] Detail fetch error:', e);
      return null;
    }
  }
}
