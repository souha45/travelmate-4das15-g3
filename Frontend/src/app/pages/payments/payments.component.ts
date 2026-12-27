import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError, prettyJson } from '../../core/api-utils';
import {
  Facture,
  METHODES_PAIEMENT,
  Paiement,
  Remboursement,
  STATUTS_FACTURE,
  STATUTS_PAIEMENT,
} from '../../core/models';

@Component({
  selector: 'app-payments',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            Payment Service
            <span class="badge badge-neutral mono">:8086</span>
            <span class="badge badge-info">PostgreSQL</span>
          </h1>
          <p class="page-subtitle">Routes : <code>/api/payments</code>, <code>/api/payments/invoices</code>, <code>/api/payments/refunds</code></p>
        </div>
      </div>

      <div class="comm-strip">
        <div class="callout callout-sync">
          <strong>Communication Synchrone (OpenFeign — JWT transmis)</strong>
          <span><code>ReservationVolClient</code> vers <code>flight-service</code> : <code>GET /api/reservations/{{ '{id}' }}</code> (création paiement), <code>PUT .../confirmer</code> (confirmation), <code>PUT .../annuler</code> (validation remboursement).</span>
        </div>
        <div class="callout callout-async">
          <strong>Communication Asynchrone (RabbitMQ)</strong>
          <span>Toutes les créations / confirmations / validations / refus publient un message JSON sur la queue <code>paiementQueue</code> (consommé par <code>notification-service</code>).</span>
        </div>
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="tabs">
        <button class="tab-btn" [class.active]="tab() === 'paiements'" (click)="tab.set('paiements')">Paiements</button>
        <button class="tab-btn" [class.active]="tab() === 'factures'" (click)="tab.set('factures')">Factures (TVA 19%)</button>
        <button class="tab-btn" [class.active]="tab() === 'remboursements'" (click)="tab.set('remboursements')">Remboursements</button>
      </div>

      <!-- PAIEMENTS -->
      @if (tab() === 'paiements') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Créer un paiement (VOYAGEUR → ROLE_user)</h2>
            <div class="inline-row">
              <span class="badge badge-sync">Feign flight-service</span>
              <span class="badge badge-async">paiementQueue</span>
            </div>
          </div>
          <div class="form-grid">
            <div class="field"><label>Reservation ID (vol) *</label><input type="number" [(ngModel)]="payForm.reservationId" /></div>
            <div class="field"><label>Devise (3 lettres)</label><input maxlength="3" [(ngModel)]="payForm.devise" placeholder="EUR" /></div>
            <div class="field">
              <label>Méthode *</label>
              <select [(ngModel)]="payForm.methodePaiement">
                @for (m of methodes; track m) { <option [value]="m">{{ m }}</option> }
              </select>
            </div>
          </div>
          <div class="form-actions">
            <button class="btn btn-sync" (click)="createPaiement()">POST /api/payments (SYNC + ASYNC)</button>
            <button class="btn btn-secondary" (click)="loadPaiements()">Charger paiements</button>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Paiements ({{ paiements().length }})</h2>
            <select [(ngModel)]="filterStatut" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
              <option value="">Tous statuts</option>
              @for (s of statutsPaiement; track s) { <option [value]="s">{{ s }}</option> }
            </select>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Référence</th><th>Rés. Vol</th><th>Montant</th><th>Méthode</th><th>Statut</th><th>Actions</th></tr></thead>
              <tbody>
                @for (p of paiements(); track p.id) {
                  <tr>
                    <td class="mono">{{ p.id }}</td>
                    <td class="mono">{{ p.reference }}</td>
                    <td class="mono">#{{ p.reservationId }}</td>
                    <td><strong>{{ p.montant }} {{ p.devise }}</strong></td>
                    <td>{{ p.methodePaiement }}</td>
                    <td><span class="badge" [class.badge-success]="p.statut === 'REUSSI'" [class.badge-warning]="p.statut === 'EN_ATTENTE'" [class.badge-danger]="p.statut === 'ECHOUE' || p.statut.startsWith('REMBOURSE')">{{ p.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-success btn-sm" (click)="confirmPaiement(p.reservationId)">Confirmer (SYNC+ASYNC)</button>
                      <button class="btn btn-danger btn-sm" (click)="deletePaiement(p.id)">Suppr. (ADMIN)</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="empty-state">Aucun paiement chargé.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- FACTURES -->
      @if (tab() === 'factures') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Générer une facture (paiement REUSSI requis)</h2>
            <span class="badge badge-async">paiementQueue</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Reservation ID *</label><input type="number" [(ngModel)]="facForm.reservationId" /></div>
            <div class="field">
              <label>Statut</label>
              <select [(ngModel)]="facForm.statut">
                @for (s of statutsFacture; track s) { <option [value]="s">{{ s }}</option> }
              </select>
            </div>
            <div class="field"><label>Désignation ligne *</label><input [(ngModel)]="facForm.designation" placeholder="Billet de vol" /></div>
            <div class="field"><label>Quantité *</label><input type="number" min="1" [(ngModel)]="facForm.quantite" /></div>
            <div class="field"><label>Prix unitaire TTC (= montant paiement)*</label><input type="number" step="0.01" [(ngModel)]="facForm.prixUnitaire" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-async" (click)="createFacture()">POST /api/payments/invoices</button>
            <button class="btn btn-secondary" (click)="loadFactures()">Charger factures</button>
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Numéro</th><th>Paiement</th><th>HT</th><th>TVA</th><th>TTC</th><th>Statut</th><th>Actions</th></tr></thead>
              <tbody>
                @for (f of factures(); track f.id) {
                  <tr>
                    <td class="mono">{{ f.id }}</td>
                    <td class="mono">{{ f.numeroFacture }}</td>
                    <td class="mono">{{ f.paiement?.reference }}</td>
                    <td>{{ f.montantHt }}</td>
                    <td>{{ f.montantTva }}</td>
                    <td><strong>{{ f.montantTtc }}</strong></td>
                    <td><span class="badge badge-info">{{ f.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-danger btn-sm" (click)="deleteFacture(f.id)">Suppr. (ADMIN)</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="8" class="empty-state">Aucune facture chargée.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- REMBOURSEMENTS -->
      @if (tab() === 'remboursements') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Demander un remboursement (paiement REUSSI requis)</h2>
            <div class="inline-row">
              <span class="badge badge-sync">Valider → Feign annuler vol</span>
              <span class="badge badge-async">paiementQueue</span>
            </div>
          </div>
          <div class="form-grid">
            <div class="field"><label>Reservation ID *</label><input type="number" [(ngModel)]="rmbForm.reservationId" /></div>
            <div class="field"><label>Taux retenue (0.0 à 1.0)</label><input type="number" step="0.05" min="0" max="1" [(ngModel)]="rmbForm.tauxRetenue" /></div>
            <div class="field full"><label>Motif</label><input [(ngModel)]="rmbForm.motif" placeholder="Changement de programme" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-async" (click)="createRmb()">POST /api/payments/refunds</button>
            <button class="btn btn-secondary" (click)="loadRmbs()">Charger remboursements</button>
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Réf. RMB</th><th>Paiement</th><th>Initial</th><th>Retenue</th><th>Remboursé</th><th>Statut</th><th>Actions (ADMIN)</th></tr></thead>
              <tbody>
                @for (r of remboursements(); track r.id) {
                  <tr>
                    <td class="mono">{{ r.id }}</td>
                    <td class="mono">{{ r.referenceRemboursementPasserelle }}</td>
                    <td class="mono">{{ r.paiementReference }}</td>
                    <td>{{ r.montantInitial }} {{ r.devise }}</td>
                    <td>{{ (r.tauxRetenue * 100) | number:'1.0-0' }}% ({{ r.montantRetenu }})</td>
                    <td><strong>{{ r.montantRembourse }}</strong></td>
                    <td><span class="badge" [class.badge-success]="r.statut === 'EFFECTUE'" [class.badge-warning]="r.statut === 'EN_ATTENTE'" [class.badge-danger]="r.statut === 'REFUSE'">{{ r.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-success btn-sm" (click)="rmbAction(r.id, 'valider')">Valider (Feign)</button>
                      <button class="btn btn-warning btn-sm" (click)="rmbAction(r.id, 'refuser')">Refuser</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteRmb(r.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="8" class="empty-state">Aucun remboursement chargé.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      @if (resultJson()) {
        <div class="card">
          <div class="card-header"><h3 class="card-title">Dernière réponse JSON</h3><button class="btn btn-ghost btn-sm" (click)="resultJson.set('')">Effacer</button></div>
          <pre class="json-box">{{ resultJson() }}</pre>
        </div>
      }
    </div>
  `,
})
export class PaymentsComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly methodes = METHODES_PAIEMENT;
  readonly statutsPaiement = STATUTS_PAIEMENT;
  readonly statutsFacture = STATUTS_FACTURE;

  readonly tab = signal<'paiements' | 'factures' | 'remboursements'>('paiements');
  readonly feedback = signal<{ kind: 'success' | 'danger'; text: string } | null>(null);
  readonly resultJson = signal('');

  readonly paiements = signal<Paiement[]>([]);
  readonly factures = signal<Facture[]>([]);
  readonly remboursements = signal<Remboursement[]>([]);

  filterStatut = '';
  payForm = { reservationId: 1, devise: 'EUR', methodePaiement: 'CARTE_BANCAIRE' };
  facForm = { reservationId: 1, statut: 'EMISE', designation: 'Billet de vol TravelMate', quantite: 1, prixUnitaire: 250 };
  rmbForm = { reservationId: 1, tauxRetenue: 0.1, motif: 'Annulation voyage' };

  private ok(text: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }
  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  async loadPaiements(): Promise<void> {
    try {
      let params = new HttpParams();
      if (this.filterStatut) params = params.set('statut', this.filterStatut);
      const res = await firstValueFrom(this.http.get<Paiement[]>(this.config.url('/payments'), { params }));
      this.paiements.set(res || []);
      this.ok(`${this.paiements().length} paiement(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async createPaiement(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post<Paiement>(this.config.url('/payments'), this.payForm));
      this.ok(`Paiement ${res.reference} créé (Feign flight-service + RabbitMQ paiementQueue).`, res);
      this.loadPaiements();
    } catch (e) { this.fail(e); }
  }

  async confirmPaiement(reservationId: number): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.put<Paiement>(this.config.url(`/payments/confirmer/${reservationId}`), {}));
      this.ok(`Paiement ${res.reference} confirmé (Feign confirmer vol + RabbitMQ paiementQueue).`, res);
      this.loadPaiements();
    } catch (e) { this.fail(e); }
  }

  async deletePaiement(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/payments/${id}`)));
      this.ok('Paiement supprimé.');
      this.loadPaiements();
    } catch (e) { this.fail(e); }
  }

  async loadFactures(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Facture[]>(this.config.url('/payments/invoices')));
      this.factures.set(res || []);
      this.ok(`${this.factures().length} facture(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async createFacture(): Promise<void> {
    const body = {
      reservationId: Number(this.facForm.reservationId),
      statut: this.facForm.statut,
      lignes: [{ designation: this.facForm.designation, quantite: Number(this.facForm.quantite), prixUnitaire: Number(this.facForm.prixUnitaire) }],
    };
    try {
      const res = await firstValueFrom(this.http.post<Facture>(this.config.url('/payments/invoices'), body));
      this.ok(`Facture ${res.numeroFacture} créée (RabbitMQ paiementQueue).`, res);
      this.loadFactures();
    } catch (e) { this.fail(e); }
  }

  async deleteFacture(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/payments/invoices/${id}`)));
      this.ok('Facture supprimée.');
      this.loadFactures();
    } catch (e) { this.fail(e); }
  }

  async loadRmbs(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Remboursement[]>(this.config.url('/payments/refunds')));
      this.remboursements.set(res || []);
      this.ok(`${this.remboursements().length} remboursement(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async createRmb(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post<Remboursement>(this.config.url('/payments/refunds'), this.rmbForm));
      this.ok(`Remboursement ${res.referenceRemboursementPasserelle} demandé (RabbitMQ paiementQueue).`, res);
      this.loadRmbs();
    } catch (e) { this.fail(e); }
  }

  async rmbAction(id: number, action: 'valider' | 'refuser'): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.put<Remboursement>(this.config.url(`/payments/refunds/${id}/${action}`), {}));
      this.ok(`Remboursement #${id} ${action === 'valider' ? 'validé (Feign annuler vol + paiementQueue)' : 'refusé (paiementQueue)'}.`, res);
      this.loadRmbs();
    } catch (e) { this.fail(e); }
  }

  async deleteRmb(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/payments/refunds/${id}`)));
      this.ok('Remboursement supprimé.');
      this.loadRmbs();
    } catch (e) { this.fail(e); }
  }
}
