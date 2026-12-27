import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class AppConfigService {
  readonly apiBase = signal<string>(localStorage.getItem('tm_api_base') || '/api');
  readonly keycloakBase = signal<string>(localStorage.getItem('tm_kc_base') || '/keycloak');
  readonly realm = 'TravelMate';

  setApiBase(value: string): void {
    const clean = (value || '/api').trim().replace(/\/+$/, '');
    this.apiBase.set(clean);
    localStorage.setItem('tm_api_base', clean);
  }

  setKeycloakBase(value: string): void {
    const clean = (value || '/keycloak').trim().replace(/\/+$/, '');
    this.keycloakBase.set(clean);
    localStorage.setItem('tm_kc_base', clean);
  }

  url(path: string): string {
    const p = path.startsWith('/') ? path : `/${path}`;
    return `${this.apiBase()}${p}`;
  }

  tokenEndpoint(): string {
    return `${this.keycloakBase()}/realms/${this.realm}/protocol/openid-connect/token`;
  }
}
