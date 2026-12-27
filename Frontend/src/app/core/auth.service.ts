import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from './config.service';

export interface DecodedJwt {
  sub?: string;
  preferred_username?: string;
  email?: string;
  userId?: number | string;
  typePartenaire?: string;
  realm_access?: { roles?: string[] };
  exp?: number;
  iat?: number;
  iss?: string;
  [key: string]: unknown;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly token = signal<string>(localStorage.getItem('tm_jwt') || '');
  readonly refreshToken = signal<string>(localStorage.getItem('tm_refresh') || '');
  readonly notificationToken = signal<string>(localStorage.getItem('tm_notif_jwt') || '');
  readonly lastUserProfile = signal<unknown>(this.readStoredProfile());

  readonly decoded = computed<DecodedJwt | null>(() => {
    const raw = this.token();
    return raw ? this.decodeJwt(raw) : null;
  });

  readonly roles = computed<string[]>(() => {
    const d = this.decoded();
    const list = d?.realm_access?.roles;
    if (!Array.isArray(list)) return [];
    return list.filter((r) => ['ADMINISTRATEUR', 'PARTENAIRE', 'VOYAGEUR'].includes(r));
  });

  readonly isAuthenticated = computed<boolean>(() => Boolean(this.token()));
  readonly isAdmin = computed<boolean>(() => this.roles().includes('ADMINISTRATEUR'));
  readonly isPartner = computed<boolean>(() => this.roles().includes('PARTENAIRE'));
  readonly isVoyageur = computed<boolean>(() => this.roles().includes('VOYAGEUR'));
  readonly isExpired = computed<boolean>(() => {
    const exp = this.decoded()?.exp;
    if (!exp) return false;
    return Date.now() >= exp * 1000;
  });

  private readStoredProfile(): unknown {
    try {
      const raw = localStorage.getItem('tm_user_profile');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  decodeJwt(raw: string): DecodedJwt | null {
    try {
      const clean = raw.replace(/^Bearer\s+/i, '').trim();
      const parts = clean.split('.');
      if (parts.length < 2) return null;
      const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
      const json = decodeURIComponent(
        atob(padded)
          .split('')
          .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join('')
      );
      return JSON.parse(json) as DecodedJwt;
    } catch {
      return null;
    }
  }

  setManualToken(raw: string): void {
    const clean = raw.replace(/^Bearer\s+/i, '').trim();
    this.token.set(clean);
    if (clean) {
      localStorage.setItem('tm_jwt', clean);
    } else {
      localStorage.removeItem('tm_jwt');
    }
  }

  setNotificationToken(raw: string): void {
    const clean = raw.replace(/^Bearer\s+/i, '').trim();
    this.notificationToken.set(clean);
    if (clean) {
      localStorage.setItem('tm_notif_jwt', clean);
    } else {
      localStorage.removeItem('tm_notif_jwt');
    }
  }

  setLastUserProfile(profile: unknown): void {
    this.lastUserProfile.set(profile);
    if (profile) {
      localStorage.setItem('tm_user_profile', JSON.stringify(profile));
    } else {
      localStorage.removeItem('tm_user_profile');
    }
  }

  async loginWithKeycloak(
    username: string,
    password: string,
    clientId: string,
    clientSecret?: string
  ): Promise<DecodedJwt | null> {
    let body = new HttpParams()
      .set('grant_type', 'password')
      .set('client_id', clientId.trim())
      .set('username', username.trim())
      .set('password', password);
    if (clientSecret && clientSecret.trim()) {
      body = body.set('client_secret', clientSecret.trim());
    }
    const headers = new HttpHeaders({ 'Content-Type': 'application/x-www-form-urlencoded' });
    const res = await firstValueFrom(
      this.http.post<{ access_token: string; refresh_token?: string }>(
        this.config.tokenEndpoint(),
        body.toString(),
        { headers }
      )
    );
    this.setManualToken(res.access_token);
    if (res.refresh_token) {
      this.refreshToken.set(res.refresh_token);
      localStorage.setItem('tm_refresh', res.refresh_token);
    }
    return this.decoded();
  }

  logout(): void {
    this.token.set('');
    this.refreshToken.set('');
    this.lastUserProfile.set(null);
    localStorage.removeItem('tm_jwt');
    localStorage.removeItem('tm_refresh');
    localStorage.removeItem('tm_user_profile');
  }
}
