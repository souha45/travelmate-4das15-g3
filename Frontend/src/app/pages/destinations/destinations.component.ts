import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError, prettyJson } from '../../core/api-utils';
import {
  Activite,
  AvisDestination,
  CATEGORIES_ACTIVITE,
  Destination,
  MeteoReponse,
  PageResponse,
  TYPES_DESTINATION,
} from '../../core/models';

@Component({
  selector: 'app-destinations',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            Destination Service
            <span class="badge badge-neutral mono">:8085</span>
            <span class="badge badge-info">MongoDB</span>
          </h1>
          <p class="page-subtitle">
            Routes : <code>/api/destinations/**</code>, <code>/api/activites/**</code>, <code>/api/avis/**</code>, <code>/api/favoris/**</code>
          </p>
        </div>
      </div>

      <div class="comm-strip">
        <div class="callout callout-sync">
          <strong>Communication Synchrone (OpenFeign)</strong>
          <span>1) <code>GET /destinations/{{ '{id}' }}/meteo</code> → Open-Meteo API (cache 30 min).<br>2) <code>POST /activites/{{ '{id}' }}/avis</code> → <code>USERS GET /users/{{ '{id}' }}</code> (JWT transmis).</span>
        </div>
        <div class="callout callout-async">
          <strong>Communication Asynchrone (RabbitMQ)</strong>
          <span>Publie <code>review.posted</code> sur <code>destination.events</code> (vers <code>notification-service</code>). Consomme <code>user.deleted</code> (supprime favoris &amp; anonymise avis).</span>
        </div>
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="tabs">
        <button class="tab-btn" [class.active]="tab() === 'dest'" (click)="tab.set('dest')">Destinations &amp; Météo</button>
        <button class="tab-btn" [class.active]="tab() === 'act'" (click)="tab.set('act')">Activités &amp; Avis</button>
        <button class="tab-btn" [class.active]="tab() === 'fav'" (click)="tab.set('fav')">Favoris (JWT)</button>
      </div>

      <!-- DESTINATIONS -->
      @if (tab() === 'dest') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">{{ editingDestId ? 'Modifier destination' : 'Créer une destination (ADMIN)' }}</h2>
            @if (editingDestId) {
              <button class="btn btn-secondary btn-sm" (click)="resetDestForm()">Annuler édition</button>
            }
          </div>
          <div class="form-grid">
            <div class="field"><label>Nom *</label><input [(ngModel)]="destForm.nom" placeholder="Tunis" /></div>
            <div class="field">
              <label>Type *</label>
              <select [(ngModel)]="destForm.type">
                @for (t of types; track t) { <option [value]="t">{{ t }}</option> }
              </select>
            </div>
            <div class="field"><label>Pays *</label><input [(ngModel)]="destForm.pays" placeholder="Tunisie" /></div>
            <div class="field"><label>Code pays</label><input [(ngModel)]="destForm.codePays" placeholder="TN" /></div>
            <div class="field"><label>Latitude *</label><input type="number" step="0.0001" [(ngModel)]="destForm.latitude" /></div>
            <div class="field"><label>Longitude *</label><input type="number" step="0.0001" [(ngModel)]="destForm.longitude" /></div>
            <div class="field"><label>Climat</label><input [(ngModel)]="destForm.climat" placeholder="Méditerranéen" /></div>
            <div class="field"><label>Meilleure saison</label><input [(ngModel)]="destForm.meilleureSaison" placeholder="Printemps / Automne" /></div>
            <div class="field"><label>Langue</label><input [(ngModel)]="destForm.langue" placeholder="Arabe / Français" /></div>
            <div class="field"><label>Devise</label><input [(ngModel)]="destForm.devise" placeholder="TND" /></div>
            <div class="field full"><label>Description</label><textarea [(ngModel)]="destForm.description"></textarea></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-primary" (click)="saveDest()">{{ editingDestId ? 'PUT /destinations/{id}' : 'POST /destinations' }}</button>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Catalogue des destinations ({{ destinations().length }})</h2>
            <div class="inline-row">
              <input [(ngModel)]="search" placeholder="Recherche..." style="width:150px;padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px" />
              <input [(ngModel)]="filterPays" placeholder="Pays" style="width:110px;padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px" />
              <select [(ngModel)]="filterType" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
                <option value="">Tous types</option>
                @for (t of types; track t) { <option [value]="t">{{ t }}</option> }
              </select>
              <button class="btn btn-primary btn-sm" (click)="loadDestinations()">Charger</button>
              <button class="btn btn-secondary btn-sm" (click)="loadPays()">Liste pays</button>
            </div>
          </div>

          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>ID</th><th>Nom</th><th>Type</th><th>Pays</th><th>Coords</th><th>Actif</th><th>Actions</th></tr>
              </thead>
              <tbody>
                @for (d of destinations(); track d.id) {
                  <tr>
                    <td class="mono">{{ d.id.slice(0, 8) }}...</td>
                    <td><strong>{{ d.nom }}</strong></td>
                    <td><span class="badge badge-info">{{ d.type }}</span></td>
                    <td>{{ d.pays }}</td>
                    <td class="mono">{{ d.coordonnees?.latitude }}, {{ d.coordonnees?.longitude }}</td>
                    <td><span class="badge" [class.badge-success]="d.actif" [class.badge-danger]="!d.actif">{{ d.actif ? 'ACTIF' : 'INACTIF' }}</span></td>
                    <td class="actions">
                      <button class="btn btn-sync btn-sm" (click)="loadMeteo(d)">Météo (Feign)</button>
                      <button class="btn btn-secondary btn-sm" (click)="selectDestForAct(d)">Activités</button>
                      <button class="btn btn-secondary btn-sm" (click)="editDest(d)">Éditer</button>
                      <button class="btn btn-warning btn-sm" (click)="toggleStatut(d)">{{ d.actif ? 'Désactiver' : 'Activer' }}</button>
                      <button class="btn btn-primary btn-sm" (click)="addFavori(d.id)">+ Favori</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="empty-state">Cliquez sur "Charger".</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>

        @if (meteo(); as m) {
          <div class="card">
            <div class="card-header">
              <div>
                <h3 class="card-title">Météo en direct — {{ m.ville }}</h3>
                <p class="card-desc">Récupérée via OpenFeign (<code>OpenMeteoClient</code>)</p>
              </div>
              <span class="badge badge-sync">SYNC Open-Meteo</span>
            </div>
            @if (m.actuelle; as a) {
              <div class="inline-row" style="margin-bottom:10px">
                <span class="badge badge-info" style="font-size:13px;padding:5px 10px">{{ a.temperature }} °C</span>
                <span class="badge badge-neutral">{{ a.condition }}</span>
                <span class="badge badge-neutral">Vent: {{ a.vent }} km/h</span>
                <span class="badge badge-neutral">Humidité: {{ a.humidite }}%</span>
              </div>
            }
            @if (m.previsions?.length) {
              <div class="table-wrap">
                <table>
                  <thead><tr><th>Date</th><th>Min</th><th>Max</th><th>Condition</th><th>Vent</th></tr></thead>
                  <tbody>
                    @for (p of m.previsions; track p.date) {
                      <tr>
                        <td class="mono">{{ p.date }}</td>
                        <td>{{ p.tempMin }}°C</td>
                        <td>{{ p.tempMax }}°C</td>
                        <td>{{ p.condition }}</td>
                        <td>{{ p.vent }} km/h</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            }
          </div>
        }
      }

      <!-- ACTIVITES & AVIS -->
      @if (tab() === 'act') {
        <div class="card" style="padding:12px 16px">
          <div class="inline-row">
            <label><strong>Destination ID :</strong></label>
            <input [(ngModel)]="selectedDestId" placeholder="ID MongoDB destination" class="mono" style="width:240px;padding:6px 8px;border:1px solid var(--border-strong);border-radius:6px" />
            <select [(ngModel)]="actFilterCat" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
              <option value="">Toutes catégories</option>
              @for (c of categories; track c) { <option [value]="c">{{ c }}</option> }
            </select>
            <button class="btn btn-primary btn-sm" (click)="loadActivites()">Charger activités</button>
          </div>
        </div>

        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <h2 class="card-title">{{ editingActId ? 'Modifier activité' : 'Ajouter activité (ADMIN)' }}</h2>
              @if (editingActId) { <button class="btn btn-secondary btn-sm" (click)="editingActId = ''">Annuler</button> }
            </div>
            <div class="form-grid">
              <div class="field"><label>Nom *</label><input [(ngModel)]="actForm.nom" /></div>
              <div class="field">
                <label>Catégorie *</label>
                <select [(ngModel)]="actForm.categorie">
                  @for (c of categories; track c) { <option [value]="c">{{ c }}</option> }
                </select>
              </div>
              <div class="field"><label>Prix</label><input type="number" [(ngModel)]="actForm.prix" /></div>
              <div class="field"><label>Devise</label><input [(ngModel)]="actForm.devise" placeholder="EUR" /></div>
              <div class="field"><label>Lieu</label><input [(ngModel)]="actForm.lieu" /></div>
              <div class="field"><label>Horaires</label><input [(ngModel)]="actForm.horaires" /></div>
              <div class="field full"><label>Description</label><textarea [(ngModel)]="actForm.description"></textarea></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="saveActivite()">{{ editingActId ? 'PUT /activites/{id}' : 'POST /destinations/{id}/activites' }}</button>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <div>
                <h2 class="card-title">{{ editingAvisId ? 'Modifier avis' : 'Publier un avis (JWT)' }}</h2>
                <p class="card-desc">POST /api/activites/{{ '{id}' }}/avis</p>
              </div>
              <span class="badge badge-sync">Feign USERS</span>
              <span class="badge badge-async">review.posted</span>
            </div>
            <div class="form-grid">
              <div class="field full"><label>Activité ID *</label><input class="mono" [(ngModel)]="selectedActId" /></div>
              <div class="field"><label>Note (1–5) *</label><input type="number" min="1" max="5" [(ngModel)]="avisForm.note" /></div>
              <div class="field full"><label>Commentaire</label><textarea [(ngModel)]="avisForm.commentaire"></textarea></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-async" (click)="saveAvis()">{{ editingAvisId ? 'PUT /avis/{id}' : 'Publier (SYNC + ASYNC)' }}</button>
              <button class="btn btn-secondary btn-sm" (click)="loadAvis()">Charger avis</button>
              @if (editingAvisId) { <button class="btn btn-ghost btn-sm" (click)="editingAvisId = ''">Annuler</button> }
            </div>
          </div>
        </div>

        <div class="card">
          <h2 class="card-title" style="margin-bottom:10px">Activités ({{ activites().length }})</h2>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Nom</th><th>Catégorie</th><th>Prix</th><th>Note</th><th>Actions</th></tr></thead>
              <tbody>
                @for (a of activites(); track a.id) {
                  <tr>
                    <td><strong>{{ a.nom }}</strong><div class="muted mono" style="font-size:11px">{{ a.id }}</div></td>
                    <td><span class="badge badge-info">{{ a.categorie }}</span></td>
                    <td>{{ a.prix }} {{ a.devise || '' }}</td>
                    <td>{{ a.note | number:'1.1-1' }} ({{ a.nombreAvis }} avis)</td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="pickActivite(a)">Voir avis</button>
                      <button class="btn btn-secondary btn-sm" (click)="editActivite(a)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteActivite(a.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="empty-state">Aucune activité chargée.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>

        <div class="card">
          <h2 class="card-title" style="margin-bottom:10px">Avis sur l'activité ({{ avisList().length }})</h2>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Auteur</th><th>Note</th><th>Commentaire</th><th>User ID</th><th>Actions</th></tr></thead>
              <tbody>
                @for (v of avisList(); track v.id) {
                  <tr>
                    <td>{{ v.nomUtilisateur }}</td>
                    <td><span class="badge badge-warning">{{ v.note }}/5</span></td>
                    <td>{{ v.commentaire }}</td>
                    <td class="mono">{{ v.utilisateurId }}</td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="editAvis(v)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteAvis(v.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="empty-state">Aucun avis chargé.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- FAVORIS -->
      @if (tab() === 'fav') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Mes destinations favorites (JWT requis côté service)</h2>
            <div class="inline-row">
              <input [(ngModel)]="favDestId" placeholder="Destination ID" class="mono" style="width:220px;padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px" />
              <button class="btn btn-primary btn-sm" (click)="addFavori(favDestId)">Ajouter</button>
              <button class="btn btn-secondary btn-sm" (click)="loadFavoris()">Charger</button>
            </div>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Nom</th><th>Pays</th><th>Type</th><th>Action</th></tr></thead>
              <tbody>
                @for (f of favoris(); track f.id) {
                  <tr>
                    <td class="mono">{{ f.id }}</td>
                    <td><strong>{{ f.nom }}</strong></td>
                    <td>{{ f.pays }}</td>
                    <td>{{ f.type }}</td>
                    <td class="actions">
                      <button class="btn btn-danger btn-sm" (click)="removeFavori(f.id)">Retirer</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="empty-state">Aucun favori chargé.</td></tr>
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
export class DestinationsComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly types = TYPES_DESTINATION;
  readonly categories = CATEGORIES_ACTIVITE;

  readonly tab = signal<'dest' | 'act' | 'fav'>('dest');
  readonly feedback = signal<{ kind: 'success' | 'danger' | 'warning' | 'info'; text: string } | null>(null);
  readonly resultJson = signal('');
  readonly destinations = signal<Destination[]>([]);
  readonly meteo = signal<MeteoReponse | null>(null);
  readonly activites = signal<Activite[]>([]);
  readonly avisList = signal<AvisDestination[]>([]);
  readonly favoris = signal<Destination[]>([]);

  search = '';
  filterPays = '';
  filterType = '';
  editingDestId = '';
  destForm = {
    nom: '',
    type: 'VILLE',
    pays: '',
    codePays: 'TN',
    latitude: 36.8065,
    longitude: 10.1815,
    climat: '',
    meilleureSaison: '',
    langue: '',
    devise: '',
    description: '',
  };

  selectedDestId = '';
  actFilterCat = '';
  editingActId = '';
  actForm = { nom: '', categorie: 'CULTURE', prix: 0, devise: 'EUR', lieu: '', horaires: '', description: '' };

  selectedActId = '';
  editingAvisId = '';
  avisForm = { note: 5, commentaire: '' };

  favDestId = '';

  private ok(text: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }
  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  async loadDestinations(): Promise<void> {
    try {
      let params = new HttpParams().set('page', 0).set('size', 30);
      if (this.search) params = params.set('recherche', this.search);
      if (this.filterPays) params = params.set('pays', this.filterPays);
      if (this.filterType) params = params.set('type', this.filterType);
      const res = await firstValueFrom(this.http.get<PageResponse<Destination>>(this.config.url('/destinations'), { params }));
      this.destinations.set(res.content || []);
      this.ok(`${this.destinations().length} destination(s) chargée(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async loadPays(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<string[]>(this.config.url('/destinations/pays')));
      this.ok(`Pays disponibles : ${res.join(', ')}`, res);
    } catch (e) { this.fail(e); }
  }

  async saveDest(): Promise<void> {
    const body = {
      nom: this.destForm.nom,
      type: this.destForm.type,
      pays: this.destForm.pays,
      codePays: this.destForm.codePays || undefined,
      climat: this.destForm.climat || undefined,
      meilleureSaison: this.destForm.meilleureSaison || undefined,
      langue: this.destForm.langue || undefined,
      devise: this.destForm.devise || undefined,
      description: this.destForm.description || undefined,
      coordonnees: { latitude: Number(this.destForm.latitude), longitude: Number(this.destForm.longitude) },
    };
    try {
      const res = this.editingDestId
        ? await firstValueFrom(this.http.put<Destination>(this.config.url(`/destinations/${this.editingDestId}`), body))
        : await firstValueFrom(this.http.post<Destination>(this.config.url('/destinations'), body));
      this.ok(`Destination "${res.nom}" enregistrée.`, res);
      this.resetDestForm();
      this.loadDestinations();
    } catch (e) { this.fail(e); }
  }

  editDest(d: Destination): void {
    this.editingDestId = d.id;
    this.destForm = {
      nom: d.nom,
      type: d.type,
      pays: d.pays,
      codePays: d.codePays || '',
      latitude: d.coordonnees?.latitude ?? 0,
      longitude: d.coordonnees?.longitude ?? 0,
      climat: d.climat || '',
      meilleureSaison: d.meilleureSaison || '',
      langue: d.langue || '',
      devise: d.devise || '',
      description: d.description || '',
    };
  }

  resetDestForm(): void {
    this.editingDestId = '';
    this.destForm = { nom: '', type: 'VILLE', pays: '', codePays: 'TN', latitude: 36.8065, longitude: 10.1815, climat: '', meilleureSaison: '', langue: '', devise: '', description: '' };
  }

  async toggleStatut(d: Destination): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.patch<Destination>(this.config.url(`/destinations/${d.id}/statut`), { actif: !d.actif }));
      this.ok(`Statut de "${d.nom}" -> ${res.actif ? 'ACTIF' : 'INACTIF'}.`, res);
      this.loadDestinations();
    } catch (e) { this.fail(e); }
  }

  async loadMeteo(d: Destination): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<MeteoReponse>(this.config.url(`/destinations/${d.id}/meteo`)));
      this.meteo.set(res);
      this.ok(`Météo Open-Meteo (Feign SYNC) chargée pour ${res.ville}.`, res);
    } catch (e) { this.fail(e); }
  }

  selectDestForAct(d: Destination): void {
    this.selectedDestId = d.id;
    this.tab.set('act');
    this.loadActivites();
  }

  async loadActivites(): Promise<void> {
    if (!this.selectedDestId) return this.fail(new Error('Renseignez un Destination ID.'));
    try {
      let params = new HttpParams().set('page', 0).set('size', 30);
      if (this.actFilterCat) params = params.set('categorie', this.actFilterCat);
      const res = await firstValueFrom(this.http.get<PageResponse<Activite>>(this.config.url(`/destinations/${this.selectedDestId}/activites`), { params }));
      this.activites.set(res.content || []);
      this.ok(`${this.activites().length} activité(s) chargée(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveActivite(): Promise<void> {
    try {
      const res = this.editingActId
        ? await firstValueFrom(this.http.put<Activite>(this.config.url(`/activites/${this.editingActId}`), this.actForm))
        : await firstValueFrom(this.http.post<Activite>(this.config.url(`/destinations/${this.selectedDestId}/activites`), this.actForm));
      this.ok(`Activité "${res.nom}" enregistrée.`, res);
      this.editingActId = '';
      this.loadActivites();
    } catch (e) { this.fail(e); }
  }

  editActivite(a: Activite): void {
    this.editingActId = a.id;
    this.actForm = {
      nom: a.nom,
      categorie: a.categorie,
      prix: a.prix,
      devise: a.devise || 'EUR',
      lieu: a.lieu || '',
      horaires: a.horaires || '',
      description: a.description || '',
    };
  }

  async deleteActivite(id: string): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/activites/${id}`)));
      this.ok('Activité supprimée.');
      this.loadActivites();
    } catch (e) { this.fail(e); }
  }

  pickActivite(a: Activite): void {
    this.selectedActId = a.id;
    this.loadAvis();
  }

  async loadAvis(): Promise<void> {
    if (!this.selectedActId) return this.fail(new Error('Renseignez un Activité ID.'));
    try {
      const res = await firstValueFrom(this.http.get<PageResponse<AvisDestination>>(this.config.url(`/activites/${this.selectedActId}/avis?page=0&size=30`)));
      this.avisList.set(res.content || []);
      this.ok(`${this.avisList().length} avis chargé(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveAvis(): Promise<void> {
    try {
      const res = this.editingAvisId
        ? await firstValueFrom(this.http.put<AvisDestination>(this.config.url(`/avis/${this.editingAvisId}`), this.avisForm))
        : await firstValueFrom(this.http.post<AvisDestination>(this.config.url(`/activites/${this.selectedActId}/avis`), this.avisForm));
      this.ok(
        this.editingAvisId
          ? 'Avis modifié.'
          : 'Avis publié ! Feign USERS appelé (nom auteur) + événement RabbitMQ review.posted envoyé.',
        res
      );
      this.editingAvisId = '';
      this.loadAvis();
    } catch (e) { this.fail(e); }
  }

  editAvis(v: AvisDestination): void {
    this.editingAvisId = v.id;
    this.avisForm = { note: v.note, commentaire: v.commentaire || '' };
  }

  async deleteAvis(id: string): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/avis/${id}`)));
      this.ok('Avis supprimé.');
      this.loadAvis();
    } catch (e) { this.fail(e); }
  }

  async loadFavoris(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Destination[]>(this.config.url('/favoris')));
      this.favoris.set(res || []);
      this.ok(`${this.favoris().length} favori(s) chargé(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async addFavori(destinationId: string): Promise<void> {
    if (!destinationId) return this.fail(new Error('Renseignez un Destination ID.'));
    try {
      const res = await firstValueFrom(this.http.post(this.config.url('/favoris'), { destinationId }));
      this.ok('Destination ajoutée aux favoris.', res);
      if (this.tab() === 'fav') this.loadFavoris();
    } catch (e) { this.fail(e); }
  }

  async removeFavori(destinationId: string): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/favoris/${destinationId}`)));
      this.ok('Favori retiré.');
      this.loadFavoris();
    } catch (e) { this.fail(e); }
  }
}
