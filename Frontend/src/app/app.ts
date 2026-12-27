import { Component, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './core/auth.service';
import { AppConfigService } from './core/config.service';
import { ApiLogEntry, ApiLogService } from './core/api-log.service';
import { formatError, prettyJson } from './core/api-utils';

interface NavItem {
  path: string;
  label: string;
  sub: string;
  icon: string;
  port: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  readonly auth = inject(AuthService);
  readonly config = inject(AppConfigService);
  readonly apiLog = inject(ApiLogService);
  private readonly http = inject(HttpClient);

  readonly navItems: NavItem[] = [
    { path: '/dashboard', label: 'Vue globale & Flows', sub: 'Sync / Async Hub', icon: '◈', port: ':8088' },
    { path: '/users', label: 'User Service', sub: 'Auth, Profil, Admin', icon: '◉', port: ':8081' },
    { path: '/destinations', label: 'Destination Service', sub: 'Lieux, Météo, Avis', icon: '◎', port: ':8085' },
    { path: '/flights', label: 'Flight Service', sub: 'Vols, Compagnies, Rés.', icon: '✈', port: ':8082' },
    { path: '/hebergements', label: 'Hébergement Service', sub: 'Hôtels, Chambres, Rés.', icon: '⌂', port: ':8083' },
    { path: '/transports', label: 'Transport Service', sub: 'Véhicules, Rés., Avis', icon: '◈', port: ':8084' },
    { path: '/payments', label: 'Payment Service', sub: 'Paiements, Factures, RMB', icon: '¤', port: ':8086' },
    { path: '/notifications', label: 'Notification Service', sub: 'RabbitMQ & Alertes', icon: '♪', port: ':8087' },
  ];

  readonly authModalOpen = signal(false);
  readonly authTab = signal<'keycloak' | 'jwt' | 'config'>('keycloak');
  readonly selectedLogId = signal<number | null>(null);
  readonly authMessage = signal<{ kind: 'success' | 'danger' | 'warning'; text: string } | null>(null);
  readonly authLoading = signal(false);

  // Keycloak form
  kcUsername = 'islem';
  kcPassword = '';
  kcClientId = 'gateway';
  kcClientSecret = '';

  // Manual JWT
  manualJwt = '';
  manualNotifJwt = '';

  // Config
  apiBaseDraft = this.config.apiBase();
  kcBaseDraft = this.config.keycloakBase();

  readonly selectedLog = computed<ApiLogEntry | null>(() => {
    const id = this.selectedLogId();
    const list = this.apiLog.entries();
    if (!id) return list[0] ?? null;
    return list.find((e) => e.id === id) ?? list[0] ?? null;
  });

  readonly pretty = prettyJson;

  openAuthModal(tab: 'keycloak' | 'jwt' | 'config' = 'keycloak'): void {
    this.authTab.set(tab);
    this.manualJwt = this.auth.token();
    this.manualNotifJwt = this.auth.notificationToken();
    this.apiBaseDraft = this.config.apiBase();
    this.kcBaseDraft = this.config.keycloakBase();
    this.authMessage.set(null);
    this.authModalOpen.set(true);
  }

  closeAuthModal(): void {
    this.authModalOpen.set(false);
  }

  async loginKeycloak(): Promise<void> {
    this.authLoading.set(true);
    this.authMessage.set(null);
    try {
      const decoded = await this.auth.loginWithKeycloak(
        this.kcUsername,
        this.kcPassword,
        this.kcClientId,
        this.kcClientSecret
      );
      const roles = this.auth.roles().join(', ') || 'aucun rôle métier';
      this.authMessage.set({
        kind: 'success',
        text: `JWT Keycloak obtenu pour ${decoded?.preferred_username || this.kcUsername} (${roles}, userId=${decoded?.userId ?? 'absent'}).`,
      });
    } catch (err) {
      this.authMessage.set({
        kind: 'danger',
        text: `Échec Keycloak : ${formatError(err)}. Note : le client "gateway" est confidentiel (client_secret requis dans Keycloak).`,
      });
    } finally {
      this.authLoading.set(false);
    }
  }

  async testUserServiceLogin(): Promise<void> {
    this.authLoading.set(true);
    this.authMessage.set(null);
    try {
      const res = await firstValueFrom(
        this.http.post(this.config.url('/auth/login'), {
          email: this.kcUsername.includes('@') ? this.kcUsername : 'louatiislem74@gmail.com',
          password: this.kcPassword,
        })
      );
      this.auth.setLastUserProfile(res);
      this.authMessage.set({
        kind: 'warning',
        text: 'Réponse /api/auth/login reçue (UserResponse), mais user-service ne retourne PAS de JWT. Utilisez Keycloak ou collez un JWT.',
      });
    } catch (err) {
      this.authMessage.set({ kind: 'danger', text: formatError(err) });
    } finally {
      this.authLoading.set(false);
    }
  }

  saveManualTokens(): void {
    this.auth.setManualToken(this.manualJwt);
    this.auth.setNotificationToken(this.manualNotifJwt);
    this.authMessage.set({
      kind: 'success',
      text: this.auth.token()
        ? `Token Keycloak enregistré (userId=${this.auth.decoded()?.userId ?? 'absent'}, rôles=${this.auth.roles().join(', ') || 'aucun'}).`
        : 'Token principal effacé.',
    });
  }

  saveConfig(): void {
    this.config.setApiBase(this.apiBaseDraft);
    this.config.setKeycloakBase(this.kcBaseDraft);
    this.authMessage.set({
      kind: 'success',
      text: `Configuration mise à jour : API = ${this.config.apiBase()}, Keycloak = ${this.config.keycloakBase()}.`,
    });
  }

  resetConfig(): void {
    this.apiBaseDraft = '/api';
    this.kcBaseDraft = '/keycloak';
    this.saveConfig();
  }

  logout(): void {
    this.auth.logout();
    this.authMessage.set({ kind: 'warning', text: 'Déconnecté (JWT principal supprimé).' });
  }

  expiryLabel(): string {
    const exp = this.auth.decoded()?.exp;
    if (!exp) return '';
    return new Date(exp * 1000).toLocaleTimeString('fr-FR', { hour12: false });
  }

  selectUserPreset(username: string): void {
    this.kcUsername = username;
  }
}
