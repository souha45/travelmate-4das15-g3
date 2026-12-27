import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError, prettyJson } from '../../core/api-utils';
import {
  AvisHebergement,
  Chambre,
  Disponibilite,
  Equipement,
  Hebergement,
  Photo,
  ReservationHebergement,
  STATUTS_RES_HEB,
  TYPES_CHAMBRE,
  TYPES_HEBERGEMENT,
} from '../../core/models';

@Component({
  selector: 'app-hebergements',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            Hébergement Service
            <span class="badge badge-neutral mono">:8083</span>
            <span class="badge badge-info">PostgreSQL</span>
          </h1>
          <p class="page-subtitle">Route Gateway : <code>/api/accommodations/**</code></p>
        </div>
      </div>

      <div class="comm-strip">
        <div class="callout callout-sync">
          <strong>Communication Synchrone (OpenFeign)</strong>
          <span>Création hébergement &amp; réservation → <code>USERS GET /internal/users/{{ '{id}' }}</code> (vérifie statut ACTIF et rôle).</span>
        </div>
        <div class="callout callout-async">
          <strong>Communication Asynchrone (RabbitMQ)</strong>
          <span>Publie sur <code>travelmate.events</code> (persisté en MySQL dans <code>notification-service</code>) : <code>reservation.creee</code>, <code>reservation.confirmee</code>, <code>reservation.annulee</code>.</span>
        </div>
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="tabs">
        <button class="tab-btn" [class.active]="tab() === 'heb'" (click)="tab.set('heb')">Hébergements</button>
        <button class="tab-btn" [class.active]="tab() === 'chambres'" (click)="tab.set('chambres')">Chambres &amp; Dispos</button>
        <button class="tab-btn" [class.active]="tab() === 'res'" (click)="tab.set('res')">Réservations</button>
        <button class="tab-btn" [class.active]="tab() === 'extras'" (click)="tab.set('extras')">Équipements / Photos / Avis</button>
      </div>

      <!-- HEBERGEMENTS -->
      @if (tab() === 'heb') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">{{ editHebId ? 'Modifier hébergement #' + editHebId : 'Créer hébergement (PARTENAIRE / ADMIN)' }}</h2>
            <span class="badge badge-sync">Feign USERS</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Nom *</label><input [(ngModel)]="hebForm.nom" placeholder="Hôtel Carthage" /></div>
            <div class="field">
              <label>Type *</label>
              <select [(ngModel)]="hebForm.type">
                @for (t of typesHeb; track t) { <option [value]="t">{{ t }}</option> }
              </select>
            </div>
            <div class="field"><label>Étoiles (1–5)*</label><input type="number" min="1" max="5" [(ngModel)]="hebForm.etoiles" /></div>
            <div class="field"><label>Adresse *</label><input [(ngModel)]="hebForm.adresse" /></div>
            <div class="field"><label>Ville</label><input [(ngModel)]="hebForm.ville" /></div>
            <div class="field"><label>Pays</label><input [(ngModel)]="hebForm.pays" /></div>
            <div class="field"><label>Latitude</label><input type="number" step="0.0001" [(ngModel)]="hebForm.latitude" /></div>
            <div class="field"><label>Longitude</label><input type="number" step="0.0001" [(ngModel)]="hebForm.longitude" /></div>
            <div class="field full"><label>Description</label><textarea [(ngModel)]="hebForm.description"></textarea></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-sync" (click)="saveHeb()">{{ editHebId ? 'PUT' : 'POST /api/accommodations (Feign)' }}</button>
            <button class="btn btn-secondary" (click)="loadHebs(false)">Charger tous</button>
            <button class="btn btn-secondary" (click)="loadHebs(true)">GET /moi (PARTENAIRE)</button>
            @if (editHebId) { <button class="btn btn-ghost" (click)="editHebId = null">Annuler</button> }
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Nom</th><th>Type</th><th>Ville / Pays</th><th>Étoiles</th><th>Partenaire</th><th>Actions</th></tr></thead>
              <tbody>
                @for (h of hebergements(); track h.id) {
                  <tr>
                    <td class="mono">{{ h.id }}</td>
                    <td><strong>{{ h.nom }}</strong></td>
                    <td><span class="badge badge-info">{{ h.type }}</span></td>
                    <td>{{ h.ville || '-' }} / {{ h.pays || '-' }}</td>
                    <td>{{ h.etoiles }} ★</td>
                    <td class="mono">#{{ h.partenaireId }}</td>
                    <td class="actions">
                      <button class="btn btn-primary btn-sm" (click)="openChambres(h.id)">Chambres</button>
                      <button class="btn btn-secondary btn-sm" (click)="editHeb(h)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteHeb(h.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="empty-state">Aucun hébergement chargé.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- CHAMBRES & DISPOS -->
      @if (tab() === 'chambres') {
        <div class="card" style="padding:12px 16px">
          <div class="inline-row">
            <label><strong>Hébergement ID :</strong></label>
            <input type="number" [(ngModel)]="selectedHebId" style="width:100px;padding:6px 8px;border:1px solid var(--border-strong);border-radius:6px" />
            <button class="btn btn-primary btn-sm" (click)="loadChambres()">Charger chambres</button>
          </div>
        </div>

        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <h2 class="card-title">{{ editChambreId ? 'Modifier chambre #' + editChambreId : 'Ajouter chambre' }}</h2>
              @if (editChambreId) { <button class="btn btn-ghost btn-sm" (click)="editChambreId = null">Annuler</button> }
            </div>
            <div class="form-grid">
              <div class="field">
                <label>Type *</label>
                <select [(ngModel)]="chambreForm.type">
                  @for (t of typesChambre; track t) { <option [value]="t">{{ t }}</option> }
                </select>
              </div>
              <div class="field"><label>Capacité *</label><input type="number" min="1" [(ngModel)]="chambreForm.capacite" /></div>
              <div class="field"><label>Prix/nuit *</label><input type="number" step="0.01" [(ngModel)]="chambreForm.prixParNuit" /></div>
              <div class="field"><label>Nombre total *</label><input type="number" min="1" [(ngModel)]="chambreForm.nombreTotal" /></div>
              <div class="field full"><label>Description</label><input [(ngModel)]="chambreForm.description" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="saveChambre()">{{ editChambreId ? 'PUT' : 'POST chambre' }}</button>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Disponibilité d'une chambre</h2>
              <span class="badge badge-neutral">Chambre #{{ selectedChambreId }}</span>
            </div>
            <div class="form-grid">
              <div class="field"><label>Chambre ID *</label><input type="number" [(ngModel)]="selectedChambreId" /></div>
              <div class="field"><label>Date *</label><input type="date" [(ngModel)]="dispoForm.date" /></div>
              <div class="field"><label>Qté restante *</label><input type="number" min="0" [(ngModel)]="dispoForm.quantiteRestante" /></div>
              <div class="field"><label>Prix *</label><input type="number" step="0.01" [(ngModel)]="dispoForm.prix" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="addDispo()">POST disponibilité</button>
              <button class="btn btn-secondary" (click)="loadDispos()">Charger dispos</button>
            </div>
          </div>
        </div>

        <div class="card">
          <h2 class="card-title" style="margin-bottom:8px">Chambres ({{ chambres().length }})</h2>
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Type</th><th>Capacité</th><th>Prix/nuit</th><th>Total</th><th>Actions</th></tr></thead>
              <tbody>
                @for (c of chambres(); track c.id) {
                  <tr>
                    <td class="mono">{{ c.id }}</td>
                    <td><span class="badge badge-info">{{ c.type }}</span></td>
                    <td>{{ c.capacite }}</td>
                    <td>{{ c.prixParNuit }}</td>
                    <td>{{ c.nombreTotal }}</td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="selectedChambreId = c.id; loadDispos()">Dispos</button>
                      <button class="btn btn-secondary btn-sm" (click)="editChambre(c)">Éditer</button>
                      <button class="btn btn-primary btn-sm" (click)="resForm.chambreId = c.id; tab.set('res')">Réserver</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteChambre(c.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="empty-state">Aucune chambre chargée.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>

        @if (dispos().length) {
          <div class="card">
            <h2 class="card-title" style="margin-bottom:8px">Disponibilités (Chambre #{{ selectedChambreId }})</h2>
            <div class="table-wrap">
              <table>
                <thead><tr><th>ID</th><th>Date</th><th>Restantes</th><th>Prix</th><th>Action</th></tr></thead>
                <tbody>
                  @for (d of dispos(); track d.id) {
                    <tr>
                      <td class="mono">{{ d.id }}</td>
                      <td class="mono">{{ d.date }}</td>
                      <td>{{ d.quantiteRestante }}</td>
                      <td>{{ d.prix }}</td>
                      <td><button class="btn btn-danger btn-sm" (click)="deleteDispo(d.id)">Suppr.</button></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </div>
        }
      }

      <!-- RESERVATIONS -->
      @if (tab() === 'res') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Créer réservation hébergement</h2>
            <div class="inline-row">
              <span class="badge badge-sync">Feign USERS</span>
              <span class="badge badge-async">reservation.creee</span>
            </div>
          </div>
          <div class="form-grid">
            <div class="field"><label>Chambre ID *</label><input type="number" [(ngModel)]="resForm.chambreId" /></div>
            <div class="field"><label>Arrivée *</label><input type="date" [(ngModel)]="resForm.dateArrivee" /></div>
            <div class="field"><label>Départ *</label><input type="date" [(ngModel)]="resForm.dateDepart" /></div>
            <div class="field"><label>Personnes *</label><input type="number" min="1" [(ngModel)]="resForm.nbPersonnes" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-async" (click)="createRes()">POST réservation (SYNC + ASYNC)</button>
            <button class="btn btn-secondary" (click)="loadRes(true)">GET /reservations/moi</button>
            <button class="btn btn-secondary" (click)="loadRes(false)">GET /reservations (ADMIN)</button>
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>User</th><th>Chambre</th><th>Dates</th><th>Pers.</th><th>Total</th><th>Statut</th><th>Transitions (ASYNC)</th></tr></thead>
              <tbody>
                @for (r of reservations(); track r.id) {
                  <tr>
                    <td class="mono">{{ r.id }}</td>
                    <td class="mono">#{{ r.userId }}</td>
                    <td class="mono">#{{ r.chambreId }}</td>
                    <td class="mono">{{ r.dateArrivee }} → {{ r.dateDepart }}</td>
                    <td>{{ r.nbPersonnes }}</td>
                    <td>{{ r.prixTotal }}</td>
                    <td><span class="badge badge-info">{{ r.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-success btn-sm" (click)="changeResStatut(r.id, 'CONFIRMEE')">Confirmer</button>
                      <button class="btn btn-warning btn-sm" (click)="changeResStatut(r.id, 'TERMINEE')">Terminer</button>
                      <button class="btn btn-danger btn-sm" (click)="changeResStatut(r.id, 'ANNULEE')">Annuler</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteRes(r.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="8" class="empty-state">Aucune réservation chargée.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- EXTRAS -->
      @if (tab() === 'extras') {
        <div class="grid-3">
          <div class="card">
            <h2 class="card-title" style="margin-bottom:8px">Équipements (ADMIN écriture)</h2>
            <div class="form-grid">
              <div class="field full"><label>Nom *</label><input [(ngModel)]="equipForm.nom" placeholder="Wi-Fi" /></div>
              <div class="field full"><label>Icône</label><input [(ngModel)]="equipForm.icone" placeholder="wifi" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary btn-sm" (click)="addEquip()">POST</button>
              <button class="btn btn-secondary btn-sm" (click)="loadEquips()">Charger</button>
            </div>
            <div class="inline-row" style="margin-top:10px">
              <input type="number" [(ngModel)]="linkHebId" placeholder="Heb ID" style="width:75px;padding:4px;border:1px solid var(--border-strong);border-radius:4px" />
              <input type="number" [(ngModel)]="linkEquipId" placeholder="Eq ID" style="width:75px;padding:4px;border:1px solid var(--border-strong);border-radius:4px" />
              <button class="btn btn-success btn-sm" (click)="linkEquip('POST')">Lier</button>
              <button class="btn btn-danger btn-sm" (click)="linkEquip('DELETE')">Délier</button>
            </div>
            <ul class="flow-list" style="margin-top:10px">
              @for (eq of equipements(); track eq.id) {
                <li><span class="mono">#{{ eq.id }}</span> {{ eq.nom }} <button class="btn btn-ghost btn-sm" (click)="deleteEquip(eq.id)">✕</button></li>
              }
            </ul>
          </div>

          <div class="card">
            <h2 class="card-title" style="margin-bottom:8px">Photos (PARTENAIRE / ADMIN)</h2>
            <div class="form-grid">
              <div class="field full"><label>URL *</label><input [(ngModel)]="photoForm.url" placeholder="https://..." /></div>
              <div class="field"><label>Ordre *</label><input type="number" [(ngModel)]="photoForm.ordre" /></div>
              <div class="field"><label>Hébergement ID *</label><input type="number" [(ngModel)]="photoForm.hebergementId" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary btn-sm" (click)="addPhoto()">POST</button>
              <button class="btn btn-secondary btn-sm" (click)="loadPhotos()">Charger</button>
            </div>
            <ul class="flow-list" style="margin-top:10px">
              @for (p of photos(); track p.id) {
                <li><span class="mono">#{{ p.id }}</span> Heb {{ p.hebergementId }} — ord. {{ p.ordre }} <button class="btn btn-ghost btn-sm" (click)="deletePhoto(p.id)">✕</button></li>
              }
            </ul>
          </div>

          <div class="card">
            <h2 class="card-title" style="margin-bottom:8px">Avis (VOYAGEUR / ADMIN)</h2>
            <div class="form-grid">
              <div class="field"><label>Heb ID *</label><input type="number" [(ngModel)]="avisForm.hebergementId" /></div>
              <div class="field"><label>Note (1–5)*</label><input type="number" min="1" max="5" [(ngModel)]="avisForm.note" /></div>
              <div class="field full"><label>Commentaire *</label><input [(ngModel)]="avisForm.commentaire" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary btn-sm" (click)="addAvis()">POST</button>
              <button class="btn btn-secondary btn-sm" (click)="loadAvis()">Charger</button>
            </div>
            <ul class="flow-list" style="margin-top:10px">
              @for (v of avis(); track v.id) {
                <li><span class="badge badge-warning">{{ v.note }}/5</span> {{ v.commentaire }} <button class="btn btn-ghost btn-sm" (click)="deleteAvis(v.id)">✕</button></li>
              }
            </ul>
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
export class HebergementsComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly typesHeb = TYPES_HEBERGEMENT;
  readonly typesChambre = TYPES_CHAMBRE;
  readonly statutsRes = STATUTS_RES_HEB;

  readonly tab = signal<'heb' | 'chambres' | 'res' | 'extras'>('heb');
  readonly feedback = signal<{ kind: 'success' | 'danger'; text: string } | null>(null);
  readonly resultJson = signal('');

  readonly hebergements = signal<Hebergement[]>([]);
  readonly chambres = signal<Chambre[]>([]);
  readonly dispos = signal<Disponibilite[]>([]);
  readonly reservations = signal<ReservationHebergement[]>([]);
  readonly equipements = signal<Equipement[]>([]);
  readonly photos = signal<Photo[]>([]);
  readonly avis = signal<AvisHebergement[]>([]);

  editHebId: number | null = null;
  hebForm = { nom: '', type: 'HOTEL', etoiles: 4, adresse: '', ville: '', pays: '', latitude: 36.8, longitude: 10.2, description: '' };

  selectedHebId = 1;
  editChambreId: number | null = null;
  chambreForm = { type: 'DOUBLE', capacite: 2, prixParNuit: 120, nombreTotal: 5, description: '' };

  selectedChambreId = 1;
  dispoForm = { date: new Date().toISOString().slice(0, 10), quantiteRestante: 5, prix: 120 };

  resForm = { chambreId: 1, dateArrivee: new Date().toISOString().slice(0, 10), dateDepart: new Date(Date.now() + 86400000 * 2).toISOString().slice(0, 10), nbPersonnes: 2 };

  equipForm = { nom: '', icone: 'wifi' };
  linkHebId = 1;
  linkEquipId = 1;
  photoForm = { url: '', ordre: 1, hebergementId: 1 };
  avisForm = { hebergementId: 1, note: 5, commentaire: '' };

  private ok(text: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }
  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  async loadHebs(moi: boolean): Promise<void> {
    try {
      const path = moi ? '/accommodations/moi' : '/accommodations';
      const res = await firstValueFrom(this.http.get<Hebergement[]>(this.config.url(path)));
      this.hebergements.set(res || []);
      this.ok(`${this.hebergements().length} hébergement(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveHeb(): Promise<void> {
    try {
      const res = this.editHebId
        ? await firstValueFrom(this.http.put<Hebergement>(this.config.url(`/accommodations/${this.editHebId}`), this.hebForm))
        : await firstValueFrom(this.http.post<Hebergement>(this.config.url('/accommodations'), this.hebForm));
      this.ok(`Hébergement "${res.nom}" enregistré (Feign USERS vérifié à la création).`, res);
      this.editHebId = null;
      this.loadHebs(false);
    } catch (e) { this.fail(e); }
  }

  editHeb(h: Hebergement): void {
    this.editHebId = h.id;
    this.hebForm = {
      nom: h.nom, type: h.type, etoiles: h.etoiles, adresse: h.adresse,
      ville: h.ville || '', pays: h.pays || '', latitude: h.latitude ?? 0, longitude: h.longitude ?? 0, description: h.description || '',
    };
  }

  async deleteHeb(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/${id}`)));
      this.ok('Hébergement supprimé.');
      this.loadHebs(false);
    } catch (e) { this.fail(e); }
  }

  openChambres(hebId: number): void {
    this.selectedHebId = hebId;
    this.tab.set('chambres');
    this.loadChambres();
  }

  async loadChambres(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Chambre[]>(this.config.url(`/accommodations/${this.selectedHebId}/chambres`)));
      this.chambres.set(res || []);
      this.ok(`${this.chambres().length} chambre(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveChambre(): Promise<void> {
    try {
      const res = this.editChambreId
        ? await firstValueFrom(this.http.put<Chambre>(this.config.url(`/accommodations/chambres/${this.editChambreId}`), this.chambreForm))
        : await firstValueFrom(this.http.post<Chambre>(this.config.url(`/accommodations/${this.selectedHebId}/chambres`), this.chambreForm));
      this.ok(`Chambre #${res.id} enregistrée.`, res);
      this.editChambreId = null;
      this.loadChambres();
    } catch (e) { this.fail(e); }
  }

  editChambre(c: Chambre): void {
    this.editChambreId = c.id;
    this.chambreForm = { type: c.type, capacite: c.capacite, prixParNuit: c.prixParNuit, nombreTotal: c.nombreTotal, description: c.description || '' };
  }

  async deleteChambre(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/chambres/${id}`)));
      this.ok('Chambre supprimée.');
      this.loadChambres();
    } catch (e) { this.fail(e); }
  }

  async loadDispos(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Disponibilite[]>(this.config.url(`/accommodations/chambres/${this.selectedChambreId}/disponibilites`)));
      this.dispos.set(res || []);
      this.ok(`${this.dispos().length} disponibilité(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async addDispo(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post(this.config.url(`/accommodations/chambres/${this.selectedChambreId}/disponibilites`), this.dispoForm));
      this.ok('Disponibilité ajoutée.', res);
      this.loadDispos();
    } catch (e) { this.fail(e); }
  }

  async deleteDispo(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/disponibilites/${id}`)));
      this.ok('Disponibilité supprimée.');
      this.loadDispos();
    } catch (e) { this.fail(e); }
  }

  async loadRes(moi: boolean): Promise<void> {
    try {
      const path = moi ? '/accommodations/reservations/moi' : '/accommodations/reservations';
      const res = await firstValueFrom(this.http.get<ReservationHebergement[]>(this.config.url(path)));
      this.reservations.set(res || []);
      this.ok(`${this.reservations().length} réservation(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async createRes(): Promise<void> {
    const body = { dateArrivee: this.resForm.dateArrivee, dateDepart: this.resForm.dateDepart, nbPersonnes: Number(this.resForm.nbPersonnes) };
    try {
      const res = await firstValueFrom(this.http.post<ReservationHebergement>(this.config.url(`/accommodations/reservations/chambres/${this.resForm.chambreId}`), body));
      this.ok(`Réservation #${res.id} créée (Feign USERS + RabbitMQ reservation.creee).`, res);
      this.loadRes(true);
    } catch (e) { this.fail(e); }
  }

  async changeResStatut(id: number, statut: string): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.put(this.config.url(`/accommodations/reservations/${id}/statut?nouveauStatut=${statut}`), {}));
      this.ok(`Statut réservation #${id} -> ${statut}.`, res);
      this.loadRes(true);
    } catch (e) { this.fail(e); }
  }

  async deleteRes(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/reservations/${id}`)));
      this.ok('Réservation supprimée.');
      this.loadRes(true);
    } catch (e) { this.fail(e); }
  }

  async loadEquips(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Equipement[]>(this.config.url('/accommodations/equipements')));
      this.equipements.set(res || []);
      this.ok(`${this.equipements().length} équipement(s).`, res);
    } catch (e) { this.fail(e); }
  }
  async addEquip(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post(this.config.url('/accommodations/equipements'), this.equipForm));
      this.ok('Équipement ajouté.', res);
      this.loadEquips();
    } catch (e) { this.fail(e); }
  }
  async deleteEquip(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/equipements/${id}`)));
      this.loadEquips();
    } catch (e) { this.fail(e); }
  }
  async linkEquip(method: 'POST' | 'DELETE'): Promise<void> {
    try {
      const url = this.config.url(`/accommodations/${this.linkHebId}/equipements/${this.linkEquipId}`);
      const res = await firstValueFrom(method === 'POST' ? this.http.post(url, {}) : this.http.delete(url));
      this.ok(`Équipement ${method === 'POST' ? 'lié' : 'délié'}.`, res);
    } catch (e) { this.fail(e); }
  }

  async loadPhotos(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Photo[]>(this.config.url('/accommodations/photos')));
      this.photos.set(res || []);
      this.ok(`${this.photos().length} photo(s).`, res);
    } catch (e) { this.fail(e); }
  }
  async addPhoto(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post(this.config.url('/accommodations/photos'), this.photoForm));
      this.ok('Photo ajoutée.', res);
      this.loadPhotos();
    } catch (e) { this.fail(e); }
  }
  async deletePhoto(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/photos/${id}`)));
      this.loadPhotos();
    } catch (e) { this.fail(e); }
  }

  async loadAvis(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<AvisHebergement[]>(this.config.url('/accommodations/avis')));
      this.avis.set(res || []);
      this.ok(`${this.avis().length} avis.`, res);
    } catch (e) { this.fail(e); }
  }
  async addAvis(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post(this.config.url('/accommodations/avis'), this.avisForm));
      this.ok('Avis ajouté.', res);
      this.loadAvis();
    } catch (e) { this.fail(e); }
  }
  async deleteAvis(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/accommodations/avis/${id}`)));
      this.loadAvis();
    } catch (e) { this.fail(e); }
  }
}
