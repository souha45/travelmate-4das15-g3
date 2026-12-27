import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { AuthService } from '../../core/auth.service';
import { cleanObject, formatError, prettyJson } from '../../core/api-utils';
import {
  NOM_ROLES,
  PageResponse,
  PartenaireResponse,
  PreferenceResponse,
  STATUTS_COMPTE,
  TYPES_PARTENAIRE,
  TYPES_VOYAGE,
  UserResponse,
} from '../../core/models';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            User Service
            <span class="badge badge-neutral mono">:8081</span>
            <span class="badge badge-info">PostgreSQL</span>
          </h1>
          <p class="page-subtitle">
            Routes Gateway (<code>StripPrefix=1</code>) : <code>/api/auth/**</code>, <code>/api/users/**</code>, <code>/api/admin/**</code>
          </p>
        </div>
      </div>

      <!-- Sync/Async Strip -->
      <div class="comm-strip">
        <div class="callout callout-sync">
          <strong>Communication Synchrone (OpenFeign)</strong>
          <span><code>DELETE /api/users/{{ '{id}' }}</code> &amp; <code>DELETE /api/admin/users/{{ '{id}' }}</code> → <code>FLIGHT-SERVICE GET /internal/bookings/by-user/{{ '{id}' }}</code> (409 si réservations actives, 503 si indisponible).</span>
        </div>
        <div class="callout callout-async">
          <strong>Communication Asynchrone (RabbitMQ)</strong>
          <span><code>POST /api/auth/register</code> → queue <code>userQueue</code>. <code>DELETE /api/users/{{ '{id}' }}</code> → exchange <code>destination.events</code> (<code>user.deleted</code>). <em>Note : DELETE admin ne publie pas user.deleted.</em></span>
        </div>
      </div>

      @if (feedback(); as fb) {
        <div class="callout callout-{{ fb.kind }}">{{ fb.text }}</div>
      }

      <div class="tabs">
        <button class="tab-btn" [class.active]="tab() === 'auth'" (click)="tab.set('auth')">Auth (Public)</button>
        <button class="tab-btn" [class.active]="tab() === 'profile'" (click)="tab.set('profile')">Mon profil &amp; Utilisateur</button>
        <button class="tab-btn" [class.active]="tab() === 'prefs'" (click)="tab.set('prefs')">Préférences &amp; Partenaire</button>
        <button class="tab-btn" [class.active]="tab() === 'admin'" (click)="tab.set('admin')">Administration (ADMIN)</button>
      </div>

      <!-- AUTH TAB -->
      @if (tab() === 'auth') {
        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <div>
                <h2 class="card-title">Inscription</h2>
                <p class="card-desc">POST /api/auth/register</p>
              </div>
              <span class="badge badge-async">userQueue</span>
            </div>
            <div class="form-grid">
              <div class="field"><label>Prénom *</label><input [(ngModel)]="reg.prenom" /></div>
              <div class="field"><label>Nom *</label><input [(ngModel)]="reg.nom" /></div>
              <div class="field"><label>Email *</label><input type="email" [(ngModel)]="reg.email" /></div>
              <div class="field"><label>Mot de passe (8+)*</label><input type="password" [(ngModel)]="reg.password" /></div>
              <div class="field">
                <label>Rôle</label>
                <select [(ngModel)]="reg.role">
                  <option value="VOYAGEUR">VOYAGEUR</option>
                  <option value="PARTENAIRE">PARTENAIRE</option>
                </select>
              </div>
              @if (reg.role === 'PARTENAIRE') {
                <div class="field"><label>Nom société *</label><input [(ngModel)]="reg.nomSociete" /></div>
                <div class="field">
                  <label>Type partenaire *</label>
                  <select [(ngModel)]="reg.typePartenaire">
                    @for (t of typesPartenaire; track t) { <option [value]="t">{{ t }}</option> }
                  </select>
                </div>
                <div class="field"><label>Numéro fiscal</label><input [(ngModel)]="reg.numeroFiscal" /></div>
              }
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="register()">Inscrire (ASYNC userQueue)</button>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <div>
                <h2 class="card-title">Vérification Login (Backend)</h2>
                <p class="card-desc">POST /api/auth/login</p>
              </div>
              <span class="badge badge-warning">Sans JWT</span>
            </div>
            <div class="callout callout-info" style="margin-bottom:10px">
              Retourne <code>UserResponse</code> sans token JWT. Pour les endpoints protégés, utilisez le bouton <strong>Connexion / JWT</strong> (Keycloak) en haut à droite.
            </div>
            <div class="form-grid">
              <div class="field full"><label>Email *</label><input type="email" [(ngModel)]="login.email" /></div>
              <div class="field full"><label>Mot de passe *</label><input type="password" [(ngModel)]="login.password" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-secondary" (click)="doLogin()">Tester login user-service</button>
            </div>
          </div>
        </div>
      }

      <!-- PROFILE TAB -->
      @if (tab() === 'profile') {
        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Charger / Modifier un utilisateur</h2>
              <div class="inline-row">
                <button class="btn btn-primary btn-sm" (click)="loadMe()">GET /users/me</button>
              </div>
            </div>
            <div class="inline-row" style="margin-bottom:12px">
              <input class="mono" style="width:120px;padding:6px 8px;border:1px solid var(--border-strong);border-radius:6px" type="number" [(ngModel)]="targetUserId" placeholder="ID user" />
              <button class="btn btn-secondary btn-sm" (click)="loadUserById()">GET /users/{{ '{id}' }}</button>
              <button class="btn btn-danger btn-sm" (click)="deleteUserById()">DELETE /users/{{ '{id}' }} (SYNC + ASYNC)</button>
            </div>
            <div class="form-grid">
              <div class="field"><label>Prénom</label><input [(ngModel)]="profile.prenom" /></div>
              <div class="field"><label>Nom</label><input [(ngModel)]="profile.nom" /></div>
              <div class="field"><label>Téléphone</label><input [(ngModel)]="profile.telephone" /></div>
              <div class="field"><label>Nationalité</label><input [(ngModel)]="profile.nationalite" /></div>
              <div class="field"><label>Date naissance</label><input type="date" [(ngModel)]="profile.dateNaissance" /></div>
              <div class="field"><label>Photo profil URL</label><input [(ngModel)]="profile.photoProfil" /></div>
              <div class="field full"><label>Adresse</label><input [(ngModel)]="profile.adresse" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" (click)="updateUser()">PUT /users/{{ '{id}' }}</button>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Changer mot de passe (Owner only)</h2>
              <span class="badge badge-neutral">PUT /users/{{ '{id}' }}/password</span>
            </div>
            <div class="form-grid">
              <div class="field full"><label>Ancien mot de passe *</label><input type="password" [(ngModel)]="pwd.ancienMotDePasse" /></div>
              <div class="field full"><label>Nouveau mot de passe (8+)*</label><input type="password" [(ngModel)]="pwd.nouveauMotDePasse" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-warning" (click)="changePassword()">Modifier le mot de passe</button>
            </div>
          </div>
        </div>
      }

      <!-- PREFS & PARTNER TAB -->
      @if (tab() === 'prefs') {
        <div class="card" style="padding:12px 16px">
          <div class="inline-row">
            <label><strong>User ID cible :</strong></label>
            <input type="number" [(ngModel)]="targetUserId" style="width:120px;padding:6px 8px;border:1px solid var(--border-strong);border-radius:6px" placeholder="ID" />
            <button class="btn btn-secondary btn-sm" (click)="loadPreferences()">Charger préférences</button>
            <button class="btn btn-secondary btn-sm" (click)="loadPartner()">Charger profil partenaire</button>
          </div>
        </div>

        <div class="grid-2">
          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Préférences utilisateur</h2>
              <span class="badge badge-neutral">/users/{{ '{id}' }}/preferences</span>
            </div>
            <div class="form-grid">
              <div class="field">
                <label>Type de voyage</label>
                <select [(ngModel)]="pref.typeVoyagePrefere">
                  <option value="">--</option>
                  @for (t of typesVoyage; track t) { <option [value]="t">{{ t }}</option> }
                </select>
              </div>
              <div class="field"><label>Destination préférée</label><input [(ngModel)]="pref.destinationPreferee" /></div>
              <div class="field"><label>Langue</label><input [(ngModel)]="pref.languePreferee" placeholder="fr" /></div>
              <div class="field"><label>Devise</label><input [(ngModel)]="pref.devisePreferee" placeholder="EUR" /></div>
              <div class="field"><label>Budget min</label><input type="number" [(ngModel)]="pref.budgetMin" /></div>
              <div class="field"><label>Budget max</label><input type="number" [(ngModel)]="pref.budgetMax" /></div>
              <div class="field"><label>Nb voyageurs</label><input type="number" [(ngModel)]="pref.nombreVoyageursPrefere" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary btn-sm" (click)="savePreferences('POST')">POST</button>
              <button class="btn btn-warning btn-sm" (click)="savePreferences('PUT')">PUT</button>
              <button class="btn btn-danger btn-sm" (click)="deletePreferences()">DELETE</button>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2 class="card-title">Profil Partenaire</h2>
              <span class="badge badge-neutral">/users/{{ '{id}' }}/partner-profile</span>
            </div>
            <div class="form-grid">
              <div class="field full"><label>Nom société *</label><input [(ngModel)]="partner.nomSociete" /></div>
              <div class="field">
                <label>Type partenaire *</label>
                <select [(ngModel)]="partner.typePartenaire">
                  @for (t of typesPartenaire; track t) { <option [value]="t">{{ t }}</option> }
                </select>
              </div>
              <div class="field"><label>Numéro fiscal</label><input [(ngModel)]="partner.numeroFiscal" /></div>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary btn-sm" (click)="savePartner('POST')">POST</button>
              <button class="btn btn-warning btn-sm" (click)="savePartner('PUT')">PUT</button>
              <button class="btn btn-danger btn-sm" (click)="deletePartner()">DELETE</button>
            </div>
          </div>
        </div>
      }

      <!-- ADMIN TAB -->
      @if (tab() === 'admin') {
        <div class="card">
          <div class="card-header">
            <div>
              <h2 class="card-title">Créer un utilisateur (Admin)</h2>
              <p class="card-desc">POST /api/admin/users</p>
            </div>
            <span class="badge badge-danger">ADMINISTRATEUR</span>
          </div>
          <div class="form-grid">
            <div class="field"><label>Prénom *</label><input [(ngModel)]="adminCreate.prenom" /></div>
            <div class="field"><label>Nom *</label><input [(ngModel)]="adminCreate.nom" /></div>
            <div class="field"><label>Email *</label><input type="email" [(ngModel)]="adminCreate.email" /></div>
            <div class="field"><label>Password (8+)*</label><input type="password" [(ngModel)]="adminCreate.password" /></div>
            <div class="field">
              <label>Rôle *</label>
              <select [(ngModel)]="adminCreate.role">
                @for (r of roles; track r) { <option [value]="r">{{ r }}</option> }
              </select>
            </div>
          </div>
          <div class="form-actions">
            <button class="btn btn-primary btn-sm" (click)="createAdminUser()">Créer</button>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Liste des utilisateurs ({{ users().length }})</h2>
            <div class="inline-row">
              <select [(ngModel)]="filterRole" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
                <option value="">Tous rôles</option>
                @for (r of roles; track r) { <option [value]="r">{{ r }}</option> }
              </select>
              <select [(ngModel)]="filterStatut" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
                <option value="">Tous statuts</option>
                @for (s of statuts; track s) { <option [value]="s">{{ s }}</option> }
              </select>
              <button class="btn btn-primary btn-sm" (click)="loadAdminUsers()">Recharger</button>
            </div>
          </div>

          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th><th>Nom</th><th>Email</th><th>Rôles</th><th>Statut</th><th>Partenaire</th><th>Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (u of users(); track u.id) {
                  <tr>
                    <td class="mono">{{ u.id }}</td>
                    <td>{{ u.prenom }} {{ u.nom }}</td>
                    <td class="mono">{{ u.email }}</td>
                    <td>
                      @for (r of u.roles; track r) { <span class="badge badge-info" style="margin-right:2px">{{ r }}</span> }
                    </td>
                    <td><span class="badge" [class.badge-success]="u.statut === 'ACTIF'" [class.badge-warning]="u.statut === 'EN_ATTENTE'" [class.badge-danger]="u.statut === 'BLOQUE'">{{ u.statut }}</span></td>
                    <td>{{ u.partenaire?.nomSociete || '-' }}</td>
                    <td class="actions">
                      <button class="btn btn-secondary btn-sm" (click)="pickUser(u)">Éditer</button>
                      @if (u.statut === 'EN_ATTENTE') {
                        <button class="btn btn-success btn-sm" (click)="adminAction(u.id, 'validate')">Valider</button>
                      }
                      @if (u.statut !== 'BLOQUE') {
                        <button class="btn btn-warning btn-sm" (click)="adminAction(u.id, 'block')">Bloquer</button>
                      } @else {
                        <button class="btn btn-success btn-sm" (click)="adminAction(u.id, 'unblock')">Débloquer</button>
                      }
                      <button class="btn btn-danger btn-sm" (click)="adminAction(u.id, 'delete')">Suppr. (Feign)</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="empty-state">Cliquez sur "Recharger" (JWT ADMINISTRATEUR requis).</td></tr>
                }
              </tbody>
            </table>
          </div>
          <div class="inline-row" style="margin-top:12px">
            <span class="muted">Gestion rôle rapide :</span>
            <input type="number" [(ngModel)]="roleUserId" placeholder="User ID" style="width:90px;padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px" />
            <select [(ngModel)]="roleName" style="padding:5px 8px;border:1px solid var(--border-strong);border-radius:6px">
              @for (r of roles; track r) { <option [value]="r">{{ r }}</option> }
            </select>
            <button class="btn btn-success btn-sm" (click)="manageRole('POST')">+ Ajouter rôle</button>
            <button class="btn btn-danger btn-sm" (click)="manageRole('DELETE')">- Retirer rôle</button>
          </div>
        </div>
      }

      @if (resultJson()) {
        <div class="card">
          <div class="card-header">
            <h3 class="card-title">Dernière réponse JSON</h3>
            <button class="btn btn-ghost btn-sm" (click)="resultJson.set('')">Effacer</button>
          </div>
          <pre class="json-box">{{ resultJson() }}</pre>
        </div>
      }
    </div>
  `,
})
export class UsersComponent {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfigService);
  private readonly auth = inject(AuthService);

  readonly roles = NOM_ROLES;
  readonly statuts = STATUTS_COMPTE;
  readonly typesPartenaire = TYPES_PARTENAIRE;
  readonly typesVoyage = TYPES_VOYAGE;

  readonly tab = signal<'auth' | 'profile' | 'prefs' | 'admin'>('auth');
  readonly feedback = signal<{ kind: 'success' | 'danger' | 'warning' | 'info'; text: string } | null>(null);
  readonly resultJson = signal('');
  readonly users = signal<UserResponse[]>([]);

  targetUserId: number | null = this.auth.decoded()?.userId ? Number(this.auth.decoded()?.userId) : null;

  reg = {
    prenom: '',
    nom: '',
    email: '',
    password: '',
    role: 'VOYAGEUR',
    nomSociete: '',
    typePartenaire: 'COMPAGNIE_AERIENNE',
    numeroFiscal: '',
  };
  login = { email: '', password: '' };
  profile = {
    prenom: '',
    nom: '',
    telephone: '',
    nationalite: '',
    dateNaissance: '',
    photoProfil: '',
    adresse: '',
  };
  pwd = { ancienMotDePasse: '', nouveauMotDePasse: '' };
  pref = {
    typeVoyagePrefere: '',
    destinationPreferee: '',
    languePreferee: 'fr',
    devisePreferee: 'EUR',
    budgetMin: null as number | null,
    budgetMax: null as number | null,
    nombreVoyageursPrefere: null as number | null,
  };
  partner = { nomSociete: '', typePartenaire: 'HOTEL', numeroFiscal: '' };
  adminCreate = { prenom: '', nom: '', email: '', password: '', role: 'VOYAGEUR' };
  filterRole = '';
  filterStatut = '';
  roleUserId: number | null = null;
  roleName = 'PARTENAIRE';

  private ok(msg: string, data?: unknown): void {
    this.feedback.set({ kind: 'success', text: msg });
    if (data !== undefined) this.resultJson.set(prettyJson(data));
  }

  private fail(err: unknown): void {
    this.feedback.set({ kind: 'danger', text: formatError(err) });
  }

  async register(): Promise<void> {
    try {
      const payload = cleanObject({ ...this.reg });
      const res = await firstValueFrom(this.http.post<UserResponse>(this.config.url('/auth/register'), payload));
      this.ok(`Utilisateur #${res.id} inscrit. Événement envoyé vers RabbitMQ userQueue.`, res);
    } catch (e) { this.fail(e); }
  }

  async doLogin(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post<UserResponse>(this.config.url('/auth/login'), this.login));
      this.auth.setLastUserProfile(res);
      this.ok(`Login backend OK pour ${res.email} (rappel : aucun JWT retourné par /auth/login).`, res);
    } catch (e) { this.fail(e); }
  }

  async loadMe(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.get<UserResponse>(this.config.url('/users/me')));
      this.fillProfile(res);
      this.ok(`Profil connecté chargé (#${res.id}).`, res);
    } catch (e) { this.fail(e); }
  }

  async loadUserById(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const res = await firstValueFrom(this.http.get<UserResponse>(this.config.url(`/users/${this.targetUserId}`)));
      this.fillProfile(res);
      this.ok(`Utilisateur #${res.id} chargé.`, res);
    } catch (e) { this.fail(e); }
  }

  async updateUser(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const res = await firstValueFrom(
        this.http.put<UserResponse>(this.config.url(`/users/${this.targetUserId}`), cleanObject(this.profile))
      );
      this.ok(`Utilisateur #${res.id} mis à jour.`, res);
    } catch (e) { this.fail(e); }
  }

  async deleteUserById(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/users/${this.targetUserId}`)));
      this.ok(`Utilisateur #${this.targetUserId} supprimé (Feign BookingClient vérifié + événement user.deleted publié vers destination-service).`);
    } catch (e) { this.fail(e); }
  }

  async changePassword(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      await firstValueFrom(this.http.put(this.config.url(`/users/${this.targetUserId}/password`), this.pwd));
      this.ok('Mot de passe modifié (204 No Content).');
    } catch (e) { this.fail(e); }
  }

  async loadPreferences(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const res = await firstValueFrom(this.http.get<PreferenceResponse>(this.config.url(`/users/${this.targetUserId}/preferences`)));
      this.pref = {
        typeVoyagePrefere: res.typeVoyagePrefere || '',
        destinationPreferee: res.destinationPreferee || '',
        languePreferee: res.languePreferee || '',
        devisePreferee: res.devisePreferee || '',
        budgetMin: res.budgetMin ?? null,
        budgetMax: res.budgetMax ?? null,
        nombreVoyageursPrefere: res.nombreVoyageursPrefere ?? null,
      };
      this.ok('Préférences chargées.', res);
    } catch (e) { this.fail(e); }
  }

  async savePreferences(method: 'POST' | 'PUT'): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const url = this.config.url(`/users/${this.targetUserId}/preferences`);
      const body = cleanObject(this.pref);
      const res = await firstValueFrom(
        method === 'POST' ? this.http.post(url, body) : this.http.put(url, body)
      );
      this.ok(`Préférences enregistrées (${method}).`, res);
    } catch (e) { this.fail(e); }
  }

  async deletePreferences(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/users/${this.targetUserId}/preferences`)));
      this.ok('Préférences supprimées.');
    } catch (e) { this.fail(e); }
  }

  async loadPartner(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const res = await firstValueFrom(this.http.get<PartenaireResponse>(this.config.url(`/users/${this.targetUserId}/partner-profile`)));
      this.partner = {
        nomSociete: res.nomSociete || '',
        typePartenaire: res.typePartenaire || 'HOTEL',
        numeroFiscal: res.numeroFiscal || '',
      };
      this.ok('Profil partenaire chargé.', res);
    } catch (e) { this.fail(e); }
  }

  async savePartner(method: 'POST' | 'PUT'): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const url = this.config.url(`/users/${this.targetUserId}/partner-profile`);
      const res = await firstValueFrom(
        method === 'POST' ? this.http.post(url, this.partner) : this.http.put(url, this.partner)
      );
      this.ok(`Profil partenaire enregistré (${method}).`, res);
    } catch (e) { this.fail(e); }
  }

  async deletePartner(): Promise<void> {
    if (!this.targetUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      await firstValueFrom(this.http.delete(this.config.url(`/users/${this.targetUserId}/partner-profile`)));
      this.ok('Profil partenaire supprimé.');
    } catch (e) { this.fail(e); }
  }

  async loadAdminUsers(): Promise<void> {
    try {
      let params = new HttpParams().set('page', 0).set('size', 50);
      if (this.filterRole) params = params.set('role', this.filterRole);
      if (this.filterStatut) params = params.set('statut', this.filterStatut);
      const res = await firstValueFrom(this.http.get<PageResponse<UserResponse>>(this.config.url('/admin/users'), { params }));
      this.users.set(res.content || []);
      this.ok(`${this.users().length} utilisateur(s) chargé(s).`, res);
    } catch (e) { this.fail(e); }
  }

  async createAdminUser(): Promise<void> {
    try {
      const res = await firstValueFrom(this.http.post<UserResponse>(this.config.url('/admin/users'), this.adminCreate));
      this.ok(`Utilisateur admin #${res.id} créé.`, res);
      this.loadAdminUsers();
    } catch (e) { this.fail(e); }
  }

  async adminAction(id: number, action: 'validate' | 'block' | 'unblock' | 'delete'): Promise<void> {
    try {
      if (action === 'validate') {
        const res = await firstValueFrom(this.http.put(this.config.url(`/admin/partners/${id}/validate`), {}));
        this.ok(`Partenaire #${id} validé.`, res);
      } else if (action === 'block') {
        const res = await firstValueFrom(this.http.put(this.config.url(`/admin/users/${id}/block`), {}));
        this.ok(`Utilisateur #${id} bloqué.`, res);
      } else if (action === 'unblock') {
        const res = await firstValueFrom(this.http.put(this.config.url(`/admin/users/${id}/unblock`), {}));
        this.ok(`Utilisateur #${id} débloqué.`, res);
      } else {
        await firstValueFrom(this.http.delete(this.config.url(`/admin/users/${id}`)));
        this.ok(`Utilisateur #${id} supprimé (Feign BookingClient vérifié).`);
      }
      this.loadAdminUsers();
    } catch (e) { this.fail(e); }
  }

  async manageRole(method: 'POST' | 'DELETE'): Promise<void> {
    if (!this.roleUserId) return this.fail(new Error('Renseignez un User ID.'));
    try {
      const url = this.config.url(`/admin/users/${this.roleUserId}/roles/${this.roleName}`);
      const res = await firstValueFrom(method === 'POST' ? this.http.post(url, {}) : this.http.delete(url));
      this.ok(`Rôle ${this.roleName} ${method === 'POST' ? 'ajouté' : 'retiré'}.`, res);
      this.loadAdminUsers();
    } catch (e) { this.fail(e); }
  }

  pickUser(u: UserResponse): void {
    this.fillProfile(u);
    this.tab.set('profile');
  }

  private fillProfile(u: UserResponse): void {
    this.targetUserId = u.id;
    this.profile = {
      prenom: u.prenom || '',
      nom: u.nom || '',
      telephone: u.telephone || '',
      nationalite: u.nationalite || '',
      dateNaissance: u.dateNaissance || '',
      photoProfil: u.photoProfil || '',
      adresse: u.adresse || '',
    };
  }
}
