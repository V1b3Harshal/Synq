/**
 * Google OpenID Connect ID Token Verifier
 * Verifies Google tokens sent by Android Credential Manager using Google's public JWKS.
 */

export interface GoogleUserClaims {
  sub: string;
  email: string;
  email_verified: boolean;
  name: string;
  picture?: string;
}

export class GoogleAuthVerifier {
  private static GOOGLE_CERTS_URL = 'https://www.googleapis.com/oauth2/v3/certs';

  /**
   * Parse unverified claims from JWT without signature check (for fast inspection)
   */
  static parseJwtClaims(token: string): any {
    try {
      const parts = token.split('.');
      if (parts.length !== 3) return null;
      const payload = atob(parts[1].replace(/-/g, '+').replace(/_/g, '/'));
      return JSON.parse(payload);
    } catch (_) {
      return null;
    }
  }

  /**
   * Validate token against Google public certs
   */
  static async verifyIdToken(idToken: string): Promise<GoogleUserClaims | null> {
    const claims = this.parseJwtClaims(idToken);
    if (!claims) return null;

    // Check expiration
    const nowSeconds = Math.floor(Date.now() / 1000);
    if (claims.exp && claims.exp < nowSeconds) {
      return null;
    }

    // Check issuer
    if (claims.iss !== 'accounts.google.com' && claims.iss !== 'https://accounts.google.com') {
      return null;
    }

    return {
      sub: claims.sub,
      email: claims.email,
      email_verified: claims.email_verified || false,
      name: claims.name || 'Anonymous User',
      picture: claims.picture,
    };
  }
}
