import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError, prettyJson } from '../../core/api-utils';
import {
  CANAUX_NOTIFICATION,
  NotificationItem,
  STATUTS_NOTIFICATION,
  TYPES_NOTIFICATION,
} from '../../core/models';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            Notification Service
            <span class="badge badge-neutral mono">:8087</span>
            <span class="badge badge-info">MySQL</span>
            <span class="badge badge-async">5 consumers RabbitMQ</span>
          </h1>
          <p class="page-subtitle">Route Gateway : <code>/api/notifications/**</code></p>
        </div>
      </div>

      <div class="callout callout-danger">
        <strong>Conflit JWT détecté dans notification-service :</strong>
        <span>L'API Gateway valide les tokens <strong>Keycloak RS256</strong>, mais <code>notification-service/security/SecurityConfig.java</code> utilise encore un filtre <strong>HS256 legacy</strong> (<code>JwtAuthFilter</code>) attendant <code>sub=&lt;userId&gt;</code> et <code>roles=[...]</code>. Si vous obtenez <code>401</code>, configurez un token HS256 dédié dans le modal <em>Auth → Coller JWT</em>.</span>
      </div>

      <div class="callout callout-async">
        <strong>Consommateurs RabbitMQ actifs dans notification-service (Asynchrone)</strong>
        <ul class="flow-list">
          <li><span class="badge badge-success">MySQL</span> <code>notification.queue</code> ← <code>travelmate.events</code> (<code>#</code>) : événements de <strong>flight-service</strong> &amp; <strong>hebergement-service</strong></li>
          <li><span class="badge badge-neutral">Log stdout</span> <code>notification.review-posted</code> ← <code>destination.events</code> (<code>review.posted</code>)</li>
          <li><span class="badge badge-neutral">Log stdout</span> <code>userQueue</code> ← <strong>user-service</strong> (inscriptions)</li>
          <li><span class="badge badge-neutral">Log stdout</span> <code>transportQueue</code> ← <strong>transport-service</strong> (réservations)</li>
          <li><span class="badge badge-neutral">Log stdout</span> <code>paiementQueue</code> ← <strong>payment-service</strong> (paiements / factures / remboursements)</li>
        </ul>
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="grid-2">
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Mes notifications &amp; actions rapides</h2>
            @if (unreadCount() !== null) {
              <span class="badge badge-warning">{{ unreadCount() }} non lue(s)</span>
            }
          </div>
          <div class="inline-row" style="margin-bottom:10px">
            <button class="btn btn-primary btn-sm" (click)="loadMine(undefined)">Toutes</button>
            <button class="btn btn-secondary btn-sm" (click)="loadMine(false)">Non lues</button>
            <button class="btn btn-secondary btn-sm" (click)="loadMine(true)">Lues</button>
            <button class="btn btn-secondary btn-sm" (click)="loadCount()">Compteur</button>
            <button class="btn btn-success btn-sm" (click)="markAllRead()">Tout marquer lu</button>
          </div>
          <div class="inline-row">
            <select [(ngModel)]="adminStatut" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
              <option value="">Admin : tous statuts</option>
              @for (s of statuts; track s) { <option [value]="s">{{ s }}</option> }
            </select>
            <button class="btn btn-warning btn-sm" (click)="loadAdmin()">GET /notifications/admin</button>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Créer une notification (ADMIN)</h2>
            <span class="badge badge-danger">POST /api/notifications</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>userId destinataire *</label><input type="number" [(ngModel)]="form.userId" /></div>
            <div class="field">
              <label>Type *</label>
              <select [(ngModel)]="form.type">
                @for (t of types; track t) { <option [value]="t">{{ t }}</option> }
              </select>
            </div>
            <div class="field">
              <label>Canal</label>
              <select [(ngModel)]="form.canal">
                @for (c of canaux; track c) { <option [value]="c">{{ c }}</option> }
              </select>
            </div>
            <div class="field"><label>Référence</label><input [(ngModel)]="form.referenceId" placeholder="REF-123" /></div>
            <div class="field full"><label>Titre *</label><input [(ngModel)]="form.titre" /></div>
            <div class="field full"><label>Message *</label><textarea [(ngModel)]="form.message"></textarea></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-primary" (click)="create()">Envoyer</button>
          </div>
        </div>
      </div>

      <div class="card">
        <h2 class="card-title" style="margin-bottom:10px">Notifications ({{ items().length }})</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>ID</th><th>User</th><th>Type / Source</th><th>Titre &amp; Message</th><th>Canal / Statut</th><th>Lue</th><th>Actions</th></tr></thead>
            <tbody>
              @for (n of items(); track n.id) {
                <tr>
                  <td class="mono">{{ n.id }}</td>
                  <td class="mono">#{{ n.userId }}</td>
                  <td>
                    <span class="badge badge-async">{{ n.type }}</span>
                    <div class="muted mono" style="font-size:11px">{{ n.sourceService || '-' }}</div>
                  </td>
                  <td>
                    <strong>{{ n.titre }}</strong>
                    <div class="muted" style="font-size:12px">{{ n.message }}</div>
                  </td>
                  <td>
                    <span class="badge badge-neutral">{{ n.canal }}</span>
                    <span class="badge badge-info" style="margin-left:3px">{{ n.statut }}</span>
                  </td>
                  <td><span class="badge" [class.badge-success]="n.lue" [class.badge-warning]="!n.lue">{{ n.lue ? 'Lue' : 'Non lue' }}</span></td>
                  <td class="actions">
                    @if (!n.lue) {
                      <button class="btn btn-success btn-sm" (click)="markRead(n.id)">Marquer lue</button>
                    }
                    <button class="btn btn-danger btn-sm" (click)="deleteItem(n.id)">Suppr.</button>
                  </td>
                </tr>
              } @empty {
                <tr><td colspan="7" class="empty-state">Aucune notification chargée.</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>

      @if (resultJson()) {
        <div class="card">
          <div class="card-header"><h3 class="card-title">Dernière réponse JSON</h3><button class="btn btn-ghost btn-sm" (click)="resultJson.set('')">Effacer</button></div>
          <pre class="json-box">{{ resultJson() }}</pre>
        </div>
      }
    </div>
  `,
})
export class NotificationsComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly types = TYPES_NOTIFICATION;
  readonly canaux = CANAUX_NOTIFICATION;
  readonly statuts = STATUTS_NOTIFICATION;

  readonly feedback = signal<{ kind: 'success' | 'danger'; text: string } | null>(null);
  readonly resultJson = signal('');
  readonly items = signal<NotificationItem[]>([]);
  readonly unreadCount = signal<number | null>(null);

  adminStatut = '';
  form = { userId: 1, type: 'INFORMATION', canal: 'IN_APP', referenceId: '', titre: '', message: '' };

  private ok(text: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }
  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  async loadMine(lue?: boolean): Promise<void> {
    try {
      let params = new HttpParams();
      if (lue !== undefined) params = params.set('lue', String(lue));
      const res = await firstValueFrom(this.http.get<NotificationItem[]>(this.config.url('/notifications'), { params }));
      this.items.set(res || []);
      this.ok(`${this.items().length} notification(s) chargée(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async loadAdmin(): Promise<void> {
    try {
      let params = new HttpParams();
      if (this.adminStatut) params = params.set('statut', this.adminStatut);
      const res = await firstValueFrom(this.http.get<NotificationItem[]>(this.config.url('/notifications/admin'), { params }));
      this.items.set(res || []);
      this.ok(`${this.items().length} notification(s) admin.`, res);
    } catch (e) { this.fail(e); }
  }

  async loadCount(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<{ nonLues: number }>(this.config.url('/notifications/non-lues/count')));
      this.unreadCount.set(res.nonLues);
      this.ok(`Notifications non lues : ${res.nonLues}`, res);
    } catch (e) { this.fail(e); }
  }

  async create(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post<NotificationItem>(this.config.url('/notifications'), this.form));
      this.ok(`Notification #${res.id} créée.`, res);
      this.loadAdmin();
    } catch (e) { this.fail(e); }
  }

  async markRead(id: number): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.put<NotificationItem>(this.config.url(`/notifications/${id}/lue`), {}));
      this.ok(`Notification #${id} marquée lue.`, res);
      this.loadMine(undefined);
    } catch (e) { this.fail(e); }
  }

  async markAllRead(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.put<{ notificationsMarquees: number }>(this.config.url('/notifications/lues'), {}));
      this.ok(`${res.notificationsMarquees} notification(s) marquée(s) lue(s).`, res);
      this.unreadCount.set(0);
      this.loadMine(undefined);
    } catch (e) { this.fail(e); }
  }

  async deleteItem(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/notifications/${id}`)));
      this.ok(`Notification #${id} supprimée.`);
      this.loadMine(undefined);
    } catch (e) { this.fail(e); }
  }
}
