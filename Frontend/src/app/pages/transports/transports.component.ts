import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError, prettyJson } from '../../core/api-utils';
import {
  AvisTransport,
  CATEGORIES_VEHICULE,
  ReservationTransport,
  STATUTS_VEHICULE,
  Vehicule,
} from '../../core/models';

@Component({
  selector: 'app-transports',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            Transport Service
            <span class="badge badge-neutral mono">:8084</span>
            <span class="badge badge-info">MongoDB</span>
          </h1>
          <p class="page-subtitle">Routes : <code>/api/transports/vehicules</code>, <code>/reservations</code>, <code>/avis</code></p>
        </div>
      </div>

      <div class="comm-strip">
        <div class="callout callout-sync">
          <strong>Communication Synchrone (OpenFeign)</strong>
          <span><code>POST /api/transports/vehicules</code> → <code>USERS GET /internal/users/{{ '{partenaireId}' }}</code> (vérifie rôle PARTENAIRE et statut ACTIF).</span>
        </div>
        <div class="callout callout-async">
          <strong>Communication Asynchrone (RabbitMQ)</strong>
          <span><code>POST /api/transports/reservations/{{ '{vehiculeId}' }}</code> → publie un message String sur la queue <code>transportQueue</code> (consommé par <code>notification-service</code>).</span>
        </div>
      </div>

      <div class="callout callout-warning">
        <strong>Note sécurité :</strong> l'API Gateway autorise GET véhicules/avis sans auth, mais <code>transport-service</code> exige un JWT Keycloak sur tous ses endpoints (<code>401</code> sans token).
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="tabs">
        <button class="tab-btn" [class.active]="tab() === 'vehicules'" (click)="tab.set('vehicules')">Véhicules</button>
        <button class="tab-btn" [class.active]="tab() === 'reservations'" (click)="tab.set('reservations')">Réservations (ASYNC)</button>
        <button class="tab-btn" [class.active]="tab() === 'avis'" (click)="tab.set('avis')">Avis</button>
      </div>

      <!-- VEHICULES -->
      @if (tab() === 'vehicules') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">{{ editVehId ? 'Modifier véhicule' : 'Créer véhicule (PARTENAIRE / ADMIN)' }}</h2>
            <span class="badge badge-sync">Feign USERS</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Marque</label><input [(ngModel)]="vehForm.marque" placeholder="Toyota" /></div>
            <div class="field"><label>Modèle</label><input [(ngModel)]="vehForm.modele" placeholder="RAV4" /></div>
            <div class="field"><label>Immatriculation</label><input [(ngModel)]="vehForm.immatriculation" placeholder="220 TU 1234" /></div>
            <div class="field"><label>Places</label><input type="number" min="1" [(ngModel)]="vehForm.nombrePlaces" /></div>
            <div class="field"><label>Prix / jour (&gt; 0)*</label><input type="number" step="0.01" [(ngModel)]="vehForm.prixParJour" /></div>
            <div class="field">
              <label>Catégorie</label>
              <select [(ngModel)]="vehForm.categorie">
                @for (c of categories; track c) { <option [value]="c">{{ c }}</option> }
              </select>
            </div>
            <div class="field">
              <label>Statut</label>
              <select [(ngModel)]="vehForm.statut">
                @for (s of statuts; track s) { <option [value]="s">{{ s }}</option> }
              </select>
            </div>
            <div class="field"><label>partenaireId (Admin)</label><input type="number" [(ngModel)]="vehForm.partenaireId" placeholder="Optionnel" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-sync" (click)="saveVehicule()">{{ editVehId ? 'PUT' : 'POST /vehicules (Feign SYNC)' }}</button>
            <button class="btn btn-secondary" (click)="loadVehicules()">Charger liste</button>
            @if (editVehId) { <button class="btn btn-ghost" (click)="editVehId = ''">Annuler</button> }
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Véhicule</th><th>Immat.</th><th>Catégorie</th><th>Places</th><th>Prix/j</th><th>Statut</th><th>Actions</th></tr></thead>
              <tbody>
                @for (v of vehicules(); track v.id) {
                  <tr>
                    <td class="mono">{{ v.id.slice(0, 8) }}...</td>
                    <td><strong>{{ v.marque }} {{ v.modele }}</strong></td>
                    <td class="mono">{{ v.immatriculation }}</td>
                    <td><span class="badge badge-info">{{ v.categorie }}</span></td>
                    <td>{{ v.nombrePlaces }}</td>
                    <td>{{ v.prixParJour }}</td>
                    <td><span class="badge" [class.badge-success]="v.statut === 'DISPONIBLE'" [class.badge-warning]="v.statut !== 'DISPONIBLE'">{{ v.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-async btn-sm" (click)="pickForRes(v.id)">Réserver</button>
                      <button class="btn btn-secondary btn-sm" (click)="pickForAvis(v.id)">Avis</button>
                      <button class="btn btn-secondary btn-sm" (click)="editVeh(v)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteVeh(v.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="8" class="empty-state">Aucun véhicule chargé.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- RESERVATIONS -->
      @if (tab() === 'reservations') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">{{ editResId ? 'Modifier dates réservation' : 'Réserver un véhicule (VOYAGEUR)' }}</h2>
            <span class="badge badge-async">transportQueue</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Véhicule ID *</label><input class="mono" [(ngModel)]="resForm.vehiculeId" /></div>
            <div class="field"><label>Date début *</label><input type="date" [(ngModel)]="resForm.dateDebut" /></div>
            <div class="field"><label>Date fin *</label><input type="date" [(ngModel)]="resForm.dateFin" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-async" (click)="saveRes()">{{ editResId ? 'PUT dates' : 'POST réservation (ASYNC)' }}</button>
            <button class="btn btn-secondary" (click)="loadRes()">Charger réservations</button>
            @if (editResId) { <button class="btn btn-ghost" (click)="editResId = ''">Annuler</button> }
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Véhicule ID</th><th>User</th><th>Dates</th><th>Prix total</th><th>Statut</th><th>Actions</th></tr></thead>
              <tbody>
                @for (r of reservations(); track r.id) {
                  <tr>
                    <td class="mono">{{ r.id.slice(0, 8) }}...</td>
                    <td class="mono">{{ r.vehiculeId }}</td>
                    <td class="mono">#{{ r.userId }}</td>
                    <td class="mono">{{ r.dateDebut }} → {{ r.dateFin }}</td>
                    <td>{{ r.prixTotal }}</td>
                    <td><span class="badge badge-info">{{ r.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="editRes(r)">Modifier dates</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteRes(r.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="empty-state">Aucune réservation chargée.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- AVIS -->
      @if (tab() === 'avis') {
        <div class="card">
          <h2 class="card-title" style="margin-bottom:10px">{{ editAvisId ? 'Modifier avis' : 'Ajouter avis (VOYAGEUR)' }}</h2>
          <div class="form-grid">
            <div class="field"><label>Véhicule ID *</label><input class="mono" [(ngModel)]="avisForm.vehiculeId" /></div>
            <div class="field"><label>Note (1–5)</label><input type="number" min="1" max="5" [(ngModel)]="avisForm.note" /></div>
            <div class="field full"><label>Commentaire</label><textarea [(ngModel)]="avisForm.commentaire"></textarea></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-primary" (click)="saveAvis()">{{ editAvisId ? 'PUT' : 'POST avis' }}</button>
            <button class="btn btn-secondary" (click)="loadAvis()">Charger avis</button>
            @if (editAvisId) { <button class="btn btn-ghost" (click)="editAvisId = ''">Annuler</button> }
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Véhicule</th><th>User</th><th>Note</th><th>Commentaire</th><th>Actions</th></tr></thead>
              <tbody>
                @for (a of avisList(); track a.id) {
                  <tr>
                    <td class="mono">{{ a.id.slice(0, 8) }}...</td>
                    <td class="mono">{{ a.vehiculeId }}</td>
                    <td class="mono">#{{ a.userId }}</td>
                    <td><span class="badge badge-warning">{{ a.note }}/5</span></td>
                    <td>{{ a.commentaire }}</td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="editAvis(a)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteAvis(a.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="empty-state">Aucun avis chargé.</td></tr>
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
export class TransportsComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly categories = CATEGORIES_VEHICULE;
  readonly statuts = STATUTS_VEHICULE;

  readonly tab = signal<'vehicules' | 'reservations' | 'avis'>('vehicules');
  readonly feedback = signal<{ kind: 'success' | 'danger'; text: string } | null>(null);
  readonly resultJson = signal('');

  readonly vehicules = signal<Vehicule[]>([]);
  readonly reservations = signal<ReservationTransport[]>([]);
  readonly avisList = signal<AvisTransport[]>([]);

  editVehId = '';
  vehForm = { marque: '', modele: '', immatriculation: '', nombrePlaces: 5, prixParJour: 90, categorie: 'ECONOMIQUE', statut: 'DISPONIBLE', partenaireId: null as number | null };

  editResId = '';
  resForm = { vehiculeId: '', dateDebut: new Date().toISOString().slice(0, 10), dateFin: new Date(Date.now() + 86400000 * 3).toISOString().slice(0, 10) };

  editAvisId = '';
  avisForm = { vehiculeId: '', note: 5, commentaire: '' };

  private ok(text: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }
  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  async loadVehicules(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Vehicule[]>(this.config.url('/transports/vehicules')));
      this.vehicules.set(res || []);
      this.ok(`${this.vehicules().length} véhicule(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveVehicule(): Promise<void> {
    const body: Record<string, unknown> = { ...this.vehForm };
    if (!body['partenaireId']) delete body['partenaireId'];
    try {
      const res = this.editVehId
        ? await firstValueFrom(this.http.put<Vehicule>(this.config.url(`/transports/vehicules/${this.editVehId}`), body))
        : await firstValueFrom(this.http.post<Vehicule>(this.config.url('/transports/vehicules'), body));
      this.ok(`Véhicule ${res.marque} ${res.modele} enregistré (Feign USERS vérifié si partenaireId présent).`, res);
      this.editVehId = '';
      this.loadVehicules();
    } catch (e) { this.fail(e); }
  }

  editVeh(v: Vehicule): void {
    this.editVehId = v.id;
    this.vehForm = { marque: v.marque, modele: v.modele, immatriculation: v.immatriculation, nombrePlaces: v.nombrePlaces, prixParJour: v.prixParJour, categorie: v.categorie, statut: v.statut, partenaireId: v.partenaireId ?? null };
  }

  async deleteVeh(id: string): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/transports/vehicules/${id}`)));
      this.ok('Véhicule supprimé.');
      this.loadVehicules();
    } catch (e) { this.fail(e); }
  }

  pickForRes(id: string): void { this.resForm.vehiculeId = id; this.tab.set('reservations'); }
  pickForAvis(id: string): void { this.avisForm.vehiculeId = id; this.tab.set('avis'); }

  async loadRes(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<ReservationTransport[]>(this.config.url('/transports/reservations')));
      this.reservations.set(res || []);
      this.ok(`${this.reservations().length} réservation(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveRes(): Promise<void> {
    try {
      const res = this.editResId
        ? await firstValueFrom(this.http.put<ReservationTransport>(this.config.url(`/transports/reservations/${this.editResId}`), { dateDebut: this.resForm.dateDebut, dateFin: this.resForm.dateFin }))
        : await firstValueFrom(this.http.post<ReservationTransport>(this.config.url(`/transports/reservations/${this.resForm.vehiculeId}`), { dateDebut: this.resForm.dateDebut, dateFin: this.resForm.dateFin }));
      this.ok(this.editResId ? 'Dates modifiées.' : 'Réservation créée ! Message envoyé vers RabbitMQ transportQueue.', res);
      this.editResId = '';
      this.loadRes();
    } catch (e) { this.fail(e); }
  }

  editRes(r: ReservationTransport): void {
    this.editResId = r.id;
    this.resForm = { vehiculeId: r.vehiculeId, dateDebut: r.dateDebut, dateFin: r.dateFin };
  }

  async deleteRes(id: string): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/transports/reservations/${id}`)));
      this.ok('Réservation supprimée.');
      this.loadRes();
    } catch (e) { this.fail(e); }
  }

  async loadAvis(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<AvisTransport[]>(this.config.url('/transports/avis')));
      this.avisList.set(res || []);
      this.ok(`${this.avisList().length} avis.`, res);
    } catch (e) { this.fail(e); }
  }

  async saveAvis(): Promise<void> {
    try {
      const res = this.editAvisId
        ? await firstValueFrom(this.http.put<AvisTransport>(this.config.url(`/transports/avis/${this.editAvisId}`), { note: this.avisForm.note, commentaire: this.avisForm.commentaire }))
        : await firstValueFrom(this.http.post<AvisTransport>(this.config.url(`/transports/avis/${this.avisForm.vehiculeId}`), { note: this.avisForm.note, commentaire: this.avisForm.commentaire }));
      this.ok('Avis enregistré.', res);
      this.editAvisId = '';
      this.loadAvis();
    } catch (e) { this.fail(e); }
  }

  editAvis(a: AvisTransport): void {
    this.editAvisId = a.id;
    this.avisForm = { vehiculeId: a.vehiculeId, note: a.note, commentaire: a.commentaire };
  }

  async deleteAvis(id: string): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/transports/avis/${id}`)));
      this.ok('Avis supprimé.');
      this.loadAvis();
    } catch (e) { this.fail(e); }
  }
}
