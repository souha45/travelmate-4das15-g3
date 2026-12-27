import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError, prettyJson } from '../../core/api-utils';
import {
  Aeroport,
  Compagnie,
  ReservationVol,
  STATUTS_MODERATION,
  STATUTS_RES_VOL,
  STATUTS_VOL,
  Vol,
} from '../../core/models';

@Component({
  selector: 'app-flights',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            Flight Service
            <span class="badge badge-neutral mono">:8082</span>
            <span class="badge badge-info">MySQL</span>
          </h1>
          <p class="page-subtitle">
            Routes : <code>/api/aeroports</code>, <code>/api/compagnies</code>, <code>/api/vols</code>, <code>/api/reservations</code>
          </p>
        </div>
      </div>

      <div class="comm-strip">
        <div class="callout callout-sync">
          <strong>Communication Synchrone (OpenFeign)</strong>
          <span><code>POST /api/compagnies</code> → <code>USERS GET /internal/users/{{ '{partenaireId}' }}</code>. Expose aussi <code>GET /internal/bookings/by-user/{{ '{userId}' }}</code> (appelé par user-service).</span>
        </div>
        <div class="callout callout-async">
          <strong>Communication Asynchrone (RabbitMQ)</strong>
          <span>Publie sur <code>travelmate.events</code> (persisté en MySQL dans <code>notification-service</code>) : <code>reservation.creee/confirmee/annulee/expiree</code>, <code>vol.retarde/annule</code>, <code>compagnie.suspendue</code>.</span>
        </div>
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="tabs">
        <button class="tab-btn" [class.active]="tab() === 'aeroports'" (click)="tab.set('aeroports')">Aéroports</button>
        <button class="tab-btn" [class.active]="tab() === 'compagnies'" (click)="tab.set('compagnies')">Compagnies</button>
        <button class="tab-btn" [class.active]="tab() === 'vols'" (click)="tab.set('vols')">Vols &amp; Recherche</button>
        <button class="tab-btn" [class.active]="tab() === 'reservations'" (click)="tab.set('reservations')">Réservations</button>
      </div>

      <!-- AEROPORTS -->
      @if (tab() === 'aeroports') {
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">{{ editAeroId ? 'Modifier aéroport #' + editAeroId : 'Créer aéroport (ADMIN)' }}</h2>
            @if (editAeroId) { <button class="btn btn-secondary btn-sm" (click)="editAeroId = null">Annuler</button> }
          </div>
          <div class="form-grid">
            <div class="field"><label>Code (3 lettres)*</label><input [(ngModel)]="aeroForm.codeAeroport" placeholder="TUN" maxlength="3" /></div>
            <div class="field"><label>Nom *</label><input [(ngModel)]="aeroForm.nomAeroport" placeholder="Tunis-Carthage" /></div>
            <div class="field"><label>Ville *</label><input [(ngModel)]="aeroForm.ville" placeholder="Tunis" /></div>
            <div class="field"><label>Pays *</label><input [(ngModel)]="aeroForm.paysAeroport" placeholder="Tunisie" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-primary" (click)="saveAeroport()">{{ editAeroId ? 'PUT' : 'POST /api/aeroports' }}</button>
            <button class="btn btn-secondary" (click)="loadAeroports()">Charger liste</button>
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Code</th><th>Nom</th><th>Ville</th><th>Pays</th><th>Actions</th></tr></thead>
              <tbody>
                @for (a of aeroports(); track a.id) {
                  <tr>
                    <td class="mono">{{ a.id }}</td>
                    <td><span class="badge badge-mono badge-info">{{ a.codeAeroport }}</span></td>
                    <td>{{ a.nomAeroport }}</td>
                    <td>{{ a.ville }}</td>
                    <td>{{ a.paysAeroport }}</td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="editAeroport(a)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="deleteAeroport(a.id)">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="empty-state">Cliquez sur "Charger liste".</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- COMPAGNIES -->
      @if (tab() === 'compagnies') {
        <div class="callout callout-warning">
          <strong>Bug backend identifié dans CompagnieService :</strong> <code>PUT /api/compagnies/{{ '{id}' }}</code> suspend la compagnie et publie <code>COMPAGNIE_SUSPENDUE</code> au lieu de modifier les champs, tandis que <code>PUT /suspendre</code> ne publie pas l'événement.
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Créer une compagnie (PARTENAIRE)</h2>
            <span class="badge badge-sync">Feign USERS</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Nom *</label><input [(ngModel)]="compForm.nomCompagnie" placeholder="Tunisair" /></div>
            <div class="field"><label>Code (2-3 car.)*</label><input [(ngModel)]="compForm.codeCompagnie" placeholder="TU" maxlength="3" /></div>
            <div class="field"><label>Pays *</label><input [(ngModel)]="compForm.paysCompagnie" placeholder="Tunisie" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-sync" (click)="createCompagnie()">POST /api/compagnies (Feign SYNC)</button>
            <button class="btn btn-secondary" (click)="loadCompagnies()">Charger toutes</button>
            <button class="btn btn-secondary" (click)="loadMyCompagnie()">GET /moi (PARTENAIRE)</button>
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Code</th><th>Nom</th><th>Pays</th><th>Partenaire</th><th>Statut</th><th>Actions</th></tr></thead>
              <tbody>
                @for (c of compagnies(); track c.id) {
                  <tr>
                    <td class="mono">{{ c.id }}</td>
                    <td><span class="badge badge-mono badge-info">{{ c.codeCompagnie }}</span></td>
                    <td><strong>{{ c.nomCompagnie }}</strong></td>
                    <td>{{ c.paysCompagnie }}</td>
                    <td class="mono">#{{ c.partenaireId }}</td>
                    <td><span class="badge" [class.badge-success]="c.statut === 'ACTIVE'" [class.badge-warning]="c.statut === 'SUSPENDUE'" [class.badge-neutral]="c.statut === 'INACTIVE'">{{ c.statut }}</span></td>
                    <td class="actions">
                      <button class="btn btn-warning btn-sm" (click)="compAction(c.id, 'suspendre')">Suspendre (ADMIN)</button>
                      <button class="btn btn-success btn-sm" (click)="compAction(c.id, 'reactiver')">Réactiver</button>
                      <button class="btn btn-danger btn-sm" (click)="compAction(c.id, 'delete')">Désactiver</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="empty-state">Aucune compagnie chargée.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <!-- VOLS -->
      @if (tab() === 'vols') {
        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Recherche publique de vols</h2>
              <span class="badge badge-neutral">GET /api/vols/recherche</span>
            </div>
            <div class="form-grid">
              <div class="field"><label>Code départ *</label><input [(ngModel)]="volSearch.depart" placeholder="TUN" /></div>
              <div class="field"><label>Code arrivée *</label><input [(ngModel)]="volSearch.arrivee" placeholder="CDG" /></div>
              <div class="field"><label>Date *</label><input type="date" [(ngModel)]="volSearch.date" /></div>
              <div class="field"><label>Passagers</label><input type="number" min="1" [(ngModel)]="volSearch.passagers" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="searchVols()">Rechercher</button>
              <button class="btn btn-secondary" (click)="loadAllVols()">GET /api/vols (PART/ADMIN)</button>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2 class="card-title">{{ editVolId ? 'Modifier vol #' + editVolId : 'Créer un vol (PARTENAIRE)' }}</h2>
              @if (editVolId) { <button class="btn btn-secondary btn-sm" (click)="editVolId = null">Annuler</button> }
            </div>
            <div class="form-grid">
              <div class="field"><label>Numéro vol *</label><input [(ngModel)]="volForm.numeroVol" placeholder="TU716" /></div>
              <div class="field"><label>Départ (ISO)*</label><input type="datetime-local" [(ngModel)]="volForm.dateHeureDepart" /></div>
              <div class="field"><label>Arrivée (ISO)*</label><input type="datetime-local" [(ngModel)]="volForm.dateHeureArrivee" /></div>
              <div class="field"><label>Prix *</label><input type="number" step="0.01" [(ngModel)]="volForm.prix" /></div>
              <div class="field"><label>Places total *</label><input type="number" [(ngModel)]="volForm.nbrePlacesTotal" /></div>
              <div class="field"><label>ID Aéroport dép. *</label><input type="number" [(ngModel)]="volForm.aeroportDepartId" /></div>
              <div class="field"><label>ID Aéroport arr. *</label><input type="number" [(ngModel)]="volForm.aeroportArriveeId" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="saveVol()">{{ editVolId ? 'PUT /api/vols/{id}' : 'POST /api/vols' }}</button>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Vols ({{ vols().length }})</h2>
            <div class="inline-row">
              <select [(ngModel)]="filterStatutVol" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
                <option value="">Tous statuts</option>
                @for (s of statutsVol; track s) { <option [value]="s">{{ s }}</option> }
              </select>
              <select [(ngModel)]="filterModeration" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
                <option value="">Toute modération</option>
                @for (m of statutsMod; track m) { <option [value]="m">{{ m }}</option> }
              </select>
              <button class="btn btn-secondary btn-sm" (click)="loadAllVols()">Filtrer</button>
            </div>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Numéro</th><th>Trajet</th><th>Départ</th><th>Prix / Places</th><th>Statut</th><th>Modération</th><th>Actions</th></tr></thead>
              <tbody>
                @for (v of vols(); track v.id) {
                  <tr>
                    <td class="mono">{{ v.id }}</td>
                    <td><strong>{{ v.numeroVol }}</strong></td>
                    <td class="mono">{{ v.aeroportDepart?.codeAeroport }} → {{ v.aeroportArrivee?.codeAeroport }}</td>
                    <td class="mono">{{ v.dateHeureDepart }}</td>
                    <td>{{ v.prix }} ({{ v.nbrePlacesDispo }}/{{ v.nbrePlacesTotal }})</td>
                    <td><span class="badge" [class.badge-success]="v.statutVol === 'PROGRAMME'" [class.badge-warning]="v.statutVol === 'RETARD'" [class.badge-danger]="v.statutVol === 'ANNULE'">{{ v.statutVol }}</span></td>
                    <td><span class="badge badge-info">{{ v.moderation }}</span></td>
                    <td class="actions">
                      <button class="btn btn-success btn-sm" (click)="volAction(v.id, 'approuver')">Approuver</button>
                      <button class="btn btn-warning btn-sm" (click)="volAction(v.id, 'suspendre')">Suspendre</button>
                      <button class="btn btn-async btn-sm" (click)="volAction(v.id, 'retarder')">Retarder</button>
                      <button class="btn btn-danger btn-sm" (click)="volAction(v.id, 'annuler')">Annuler</button>
                      <button class="btn btn-secondary btn-sm" (click)="editVol(v)">Éditer</button>
                      <button class="btn btn-danger btn-sm" (click)="volAction(v.id, 'delete')">Suppr.</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="8" class="empty-state">Aucun vol chargé.</td></tr>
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
            <h2 class="card-title">Créer une réservation de vol (VOYAGEUR)</h2>
            <span class="badge badge-async">reservation.creee</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Vol ID *</label><input type="number" [(ngModel)]="resForm.volId" /></div>
            <div class="field"><label>Prénom passager *</label><input [(ngModel)]="resForm.prenom" /></div>
            <div class="field"><label>Nom passager *</label><input [(ngModel)]="resForm.nom" /></div>
            <div class="field"><label>Date naissance *</label><input type="date" [(ngModel)]="resForm.dateNaissance" /></div>
            <div class="field"><label>Passeport (6-12)*</label><input [(ngModel)]="resForm.numPasseport" placeholder="AB123456" /></div>
            <div class="field"><label>Nationalité *</label><input [(ngModel)]="resForm.nationalite" placeholder="Tunisienne" /></div>
            <div class="field"><label>Siège (ex: 12A)</label><input [(ngModel)]="resForm.numeroSiege" placeholder="12A" /></div>
          </div>
          <div class="form-actions">
            <button class="btn btn-async" (click)="createReservation()">POST /api/reservations (ASYNC)</button>
            <button class="btn btn-secondary" (click)="loadOccupiedSeats()">Sièges occupés du vol</button>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Réservations ({{ reservations().length }})</h2>
            <div class="inline-row">
              <input type="number" [(ngModel)]="confirmPaiementId" placeholder="paiementId (pour confirmer)" style="width:190px;padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px" />
              <select [(ngModel)]="filterResStatut" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
                <option value="">Tous statuts</option>
                @for (s of statutsRes; track s) { <option [value]="s">{{ s }}</option> }
              </select>
              <button class="btn btn-primary btn-sm" (click)="loadReservations()">Charger</button>
            </div>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Référence</th><th>Vol</th><th>User</th><th>Montant</th><th>Statut</th><th>Actions (ASYNC)</th></tr></thead>
              <tbody>
                @for (r of reservations(); track r.id) {
                  <tr>
                    <td class="mono">{{ r.id }}</td>
                    <td class="mono">{{ r.reference }}</td>
                    <td class="mono">{{ r.vol?.numeroVol }}</td>
                    <td class="mono">#{{ r.userId }}</td>
                    <td>{{ r.montantTotal }}</td>
                    <td><span class="badge" [class.badge-success]="r.statutReservation === 'CONFIRMEE'" [class.badge-warning]="r.statutReservation === 'EN_ATTENTE'" [class.badge-danger]="r.statutReservation === 'ANNULEE' || r.statutReservation === 'EXPIREE'">{{ r.statutReservation }}</span></td>
                    <td class="actions">
                      <button class="btn btn-success btn-sm" (click)="resAction(r.id, 'confirmer')">Confirmer</button>
                      <button class="btn btn-danger btn-sm" (click)="resAction(r.id, 'annuler')">Annuler</button>
                      <button class="btn btn-warning btn-sm" (click)="resAction(r.id, 'expirer')">Expirer (ADMIN)</button>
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

      @if (resultJson()) {
        <div class="card">
          <div class="card-header"><h3 class="card-title">Dernière réponse JSON</h3><button class="btn btn-ghost btn-sm" (click)="resultJson.set('')">Effacer</button></div>
          <pre class="json-box">{{ resultJson() }}</pre>
        </div>
      }
    </div>
  `,
})
export class FlightsComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);

  readonly statutsVol = STATUTS_VOL;
  readonly statutsMod = STATUTS_MODERATION;
  readonly statutsRes = STATUTS_RES_VOL;

  readonly tab = signal<'aeroports' | 'compagnies' | 'vols' | 'reservations'>('vols');
  readonly feedback = signal<{ kind: 'success' | 'danger' | 'warning' | 'info'; text: string } | null>(null);
  readonly resultJson = signal('');

  readonly aeroports = signal<Aeroport[]>([]);
  readonly compagnies = signal<Compagnie[]>([]);
  readonly vols = signal<Vol[]>([]);
  readonly reservations = signal<ReservationVol[]>([]);

  editAeroId: number | null = null;
  aeroForm = { codeAeroport: '', nomAeroport: '', ville: '', paysAeroport: '' };

  compForm = { nomCompagnie: '', codeCompagnie: '', paysCompagnie: '' };

  volSearch = { depart: 'TUN', arrivee: 'CDG', date: new Date().toISOString().slice(0, 10), passagers: 1 };
  filterStatutVol = '';
  filterModeration = '';
  editVolId: number | null = null;
  volForm = {
    numeroVol: '',
    dateHeureDepart: '',
    dateHeureArrivee: '',
    prix: 250,
    nbrePlacesTotal: 150,
    aeroportDepartId: 1,
    aeroportArriveeId: 2,
  };

  resForm = {
    volId: 1,
    prenom: '',
    nom: '',
    dateNaissance: '1998-05-15',
    numPasseport: 'AB123456',
    nationalite: 'Tunisienne',
    numeroSiege: '',
  };
  confirmPaiementId = 1;
  filterResStatut = '';

  private ok(text: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }
  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  private normalizeDateTime(v: string): string {
    return v && v.length === 16 ? `${v}:00` : v;
  }

  async loadAeroports(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Aeroport[]>(this.config.url('/aeroports')));
      this.aeroports.set(res || []);
      this.ok(`${this.aeroports().length} aéroport(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveAeroport(): Promise<void> {
    try {
      const res = this.editAeroId
        ? await firstValueFrom(this.http.put<Aeroport>(this.config.url(`/aeroports/${this.editAeroId}`), this.aeroForm))
        : await firstValueFrom(this.http.post<Aeroport>(this.config.url('/aeroports'), this.aeroForm));
      this.ok(`Aéroport ${res.codeAeroport} enregistré.`, res);
      this.editAeroId = null;
      this.loadAeroports();
    } catch (e) { this.fail(e); }
  }

  editAeroport(a: Aeroport): void {
    this.editAeroId = a.id;
    this.aeroForm = { codeAeroport: a.codeAeroport, nomAeroport: a.nomAeroport, ville: a.ville, paysAeroport: a.paysAeroport };
  }

  async deleteAeroport(id: number): Promise<void> {
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/aeroports/${id}`)));
      this.ok('Aéroport supprimé.');
      this.loadAeroports();
    } catch (e) { this.fail(e); }
  }

  async loadCompagnies(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Compagnie[]>(this.config.url('/compagnies')));
      this.compagnies.set(res || []);
      this.ok(`${this.compagnies().length} compagnie(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async loadMyCompagnie(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<Compagnie>(this.config.url('/compagnies/moi')));
      this.compagnies.set([res]);
      this.ok('Ma compagnie chargée.', res);
    } catch (e) { this.fail(e); }
  }

  async createCompagnie(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post<Compagnie>(this.config.url('/compagnies'), this.compForm));
      this.ok('Compagnie créée (Feign USERS /internal/users/{id} vérifié).', res);
      this.loadCompagnies();
    } catch (e) { this.fail(e); }
  }

  async compAction(id: number, action: 'suspendre' | 'reactiver' | 'delete'): Promise<void> {
    try {
      const res = action === 'delete'
        ? await firstValueFrom(this.http.delete(this.config.url(`/compagnies/${id}`)))
        : await firstValueFrom(this.http.put(this.config.url(`/compagnies/${id}/${action}`), {}));
      this.ok(`Action "${action}" effectuée sur compagnie #${id}.`, res);
      this.loadCompagnies();
    } catch (e) { this.fail(e); }
  }

  async searchVols(): Promise<void> {
    try {
      const params = new HttpParams()
        .set('depart', this.volSearch.depart)
        .set('arrivee', this.volSearch.arrivee)
        .set('date', this.volSearch.date)
        .set('passagers', this.volSearch.passagers);
      const res = await firstValueFrom(this.http.get<Vol[]>(this.config.url('/vols/recherche'), { params }));
      this.vols.set(res || []);
      this.ok(`${this.vols().length} vol(s) trouvé(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async loadAllVols(): Promise<void> {
    try {
      let params = new HttpParams();
      if (this.filterStatutVol) params = params.set('statut', this.filterStatutVol);
      if (this.filterModeration) params = params.set('moderation', this.filterModeration);
      const res = await firstValueFrom(this.http.get<Vol[]>(this.config.url('/vols'), { params }));
      this.vols.set(res || []);
      this.ok(`${this.vols().length} vol(s) chargé(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async saveVol(): Promise<void> {
    const body = {
      ...this.volForm,
      dateHeureDepart: this.normalizeDateTime(this.volForm.dateHeureDepart),
      dateHeureArrivee: this.normalizeDateTime(this.volForm.dateHeureArrivee),
    };
    try {
      const res = this.editVolId
        ? await firstValueFrom(this.http.put<Vol>(this.config.url(`/vols/${this.editVolId}`), body))
        : await firstValueFrom(this.http.post<Vol>(this.config.url('/vols'), body));
      this.ok(`Vol ${res.numeroVol} enregistré.`, res);
      this.editVolId = null;
      this.loadAllVols();
    } catch (e) { this.fail(e); }
  }

  editVol(v: Vol): void {
    this.editVolId = v.id;
    this.volForm = {
      numeroVol: v.numeroVol,
      dateHeureDepart: v.dateHeureDepart?.slice(0, 16) || '',
      dateHeureArrivee: v.dateHeureArrivee?.slice(0, 16) || '',
      prix: v.prix,
      nbrePlacesTotal: v.nbrePlacesTotal,
      aeroportDepartId: v.aeroportDepart?.id || 1,
      aeroportArriveeId: v.aeroportArrivee?.id || 2,
    };
  }

  async volAction(id: number, action: 'approuver' | 'suspendre' | 'retarder' | 'annuler' | 'delete'): Promise<void> {
    try {
      if (action === 'delete') {
        await firstValueFrom(this.http.delete(this.config.url(`/vols/${id}`)));
        this.ok(`Vol #${id} supprimé.`);
      } else if (action === 'retarder') {
        const dep = prompt('Nouvelle date/heure départ (yyyy-MM-ddTHH:mm:ss)', new Date(Date.now() + 7200000).toISOString().slice(0, 19));
        const arr = prompt('Nouvelle date/heure arrivée (yyyy-MM-ddTHH:mm:ss)', new Date(Date.now() + 14400000).toISOString().slice(0, 19));
        if (!dep || !arr) return;
        const res = await firstValueFrom(this.http.put(this.config.url(`/vols/${id}/retarder`), {
          nouvelleDateHeureDepart: dep,
          nouvelleDateHeureArrivee: arr,
        }));
        this.ok(`Vol #${id} retardé ! Événement vol.retarde publié vers notification-service.`, res);
      } else {
        const res = await firstValueFrom(this.http.put(this.config.url(`/vols/${id}/${action}`), {}));
        this.ok(`Action "${action}" effectuée sur vol #${id}.`, res);
      }
      this.loadAllVols();
    } catch (e) { this.fail(e); }
  }

  async createReservation(): Promise<void> {
    const body = {
      volId: Number(this.resForm.volId),
      passagers: [
        {
          prenom: this.resForm.prenom,
          nom: this.resForm.nom,
          dateNaissance: this.resForm.dateNaissance,
          numPasseport: this.resForm.numPasseport,
          nationalite: this.resForm.nationalite,
          numeroSiege: this.resForm.numeroSiege || undefined,
        },
      ],
    };
    try {
      const res = await firstValueFrom(this.http.post<ReservationVol>(this.config.url('/reservations'), body));
      this.ok(`Réservation ${res.reference} créée ! Événement RabbitMQ reservation.creee publié.`, res);
      this.loadReservations();
    } catch (e) { this.fail(e); }
  }

  async loadOccupiedSeats(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<string[]>(this.config.url(`/reservations/vol/${this.resForm.volId}/sieges-occupes`)));
      this.ok(`Sièges occupés : ${res.join(', ') || 'aucun'}`, res);
    } catch (e) { this.fail(e); }
  }

  async loadReservations(): Promise<void> {
    try {
      let params = new HttpParams();
      if (this.filterResStatut) params = params.set('statut', this.filterResStatut);
      const res = await firstValueFrom(this.http.get<ReservationVol[]>(this.config.url('/reservations'), { params }));
      this.reservations.set(res || []);
      this.ok(`${this.reservations().length} réservation(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async resAction(id: number, action: 'confirmer' | 'annuler' | 'expirer'): Promise<void> {
    try {
      const body = action === 'confirmer' ? { paiementId: Number(this.confirmPaiementId) } : {};
      const res = await firstValueFrom(this.http.put(this.config.url(`/reservations/${id}/${action}`), body));
      this.ok(`Réservation #${id} -> ${action} (événement RabbitMQ reservation.${action === 'confirmer' ? 'confirmee' : action === 'annuler' ? 'annulee' : 'expiree'} publié).`, res);
      this.loadReservations();
    } catch (e) { this.fail(e); }
  }
}
