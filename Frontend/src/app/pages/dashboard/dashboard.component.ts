import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AppConfigService } from '../../core/config.service';
import { formatError } from '../../core/api-utils';

interface ServiceCard {
  name: string;
  route: string;
  port: string;
  db: string;
  prefix: string;
  pingPath: string;
  authNote: string;
  sync: string[];
  async: string[];
  status?: 'idle' | 'ok' | 'err';
  statusText?: string;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1 class="page-title">
            TravelMate — Architecture &amp; Hub de test
            <span class="badge badge-info">7 microservices</span>
          </h1>
          <p class="page-subtitle">
            Testez le CRUD, les communications synchrones (OpenFeign) et asynchrones (RabbitMQ) via API Gateway (<code class="mono">{{ config.apiBase() }}</code>).
          </p>
        </div>
        <button class="btn btn-primary" (click)="pingAll()" [disabled]="pinging()">
          {{ pinging() ? 'Vérification...' : 'Tester disponibilité (GET)' }}
        </button>
      </div>

      <!-- Cards -->
      <div class="grid-3">
        @for (s of services(); track s.name) {
          <div class="card" style="display:flex;flex-direction:column;gap:10px">
            <div class="card-header" style="margin-bottom:0">
              <div>
                <div class="card-title">{{ s.name }}</div>
                <div class="card-desc mono">{{ s.port }} · {{ s.db }}</div>
              </div>
              @if (s.status === 'ok') {
                <span class="badge badge-success">{{ s.statusText }}</span>
              } @else if (s.status === 'err') {
                <span class="badge badge-danger">{{ s.statusText }}</span>
              } @else {
                <span class="badge badge-neutral">prêt</span>
              }
            </div>

            <div class="mono muted" style="font-size:11.5px">{{ s.prefix }}</div>

            <div>
              <div style="font-size:11px;font-weight:600;color:var(--sync);margin-bottom:3px">SYNC (OpenFeign / REST)</div>
              @for (item of s.sync; track item) {
                <div style="font-size:12px">• {{ item }}</div>
              } @empty {
                <div class="muted" style="font-size:12px">Aucun appel Feign sortant</div>
              }
            </div>

            <div>
              <div style="font-size:11px;font-weight:600;color:var(--async);margin-bottom:3px">ASYNC (RabbitMQ)</div>
              @for (item of s.async; track item) {
                <div style="font-size:12px">• {{ item }}</div>
              }
            </div>

            <div class="muted" style="font-size:11.5px">{{ s.authNote }}</div>

            <div class="inline-row" style="margin-top:auto">
              <a class="btn btn-primary btn-sm" [routerLink]="s.route">Ouvrir l'interface</a>
              <button class="btn btn-secondary btn-sm" (click)="pingOne(s)">Ping GET</button>
            </div>
          </div>
        }
      </div>

      <!-- Sync matrix -->
      <div class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Matrice des communications synchrones (OpenFeign)</h2>
            <p class="card-desc">Appels directs inter-services et externes déclenchés par vos actions CRUD</p>
          </div>
          <span class="badge badge-sync">SYNC</span>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Source</th>
                <th>Client Feign</th>
                <th>Cible &amp; Endpoint</th>
                <th>Déclencheur côté UI</th>
                <th>JWT transmis ?</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td><strong>user-service</strong></td>
                <td class="mono">BookingClient</td>
                <td class="mono">FLIGHT-SERVICE GET /internal/bookings/by-user/{{ '{id}' }}</td>
                <td>Supprimer un utilisateur (User / Admin)</td>
                <td><span class="badge badge-neutral">Non (interne)</span></td>
              </tr>
              <tr>
                <td><strong>destination-service</strong></td>
                <td class="mono">OpenMeteoClient</td>
                <td class="mono">https://api.open-meteo.com/v1/forecast</td>
                <td>Bouton Météo sur une destination</td>
                <td><span class="badge badge-neutral">Externe</span></td>
              </tr>
              <tr>
                <td><strong>destination-service</strong></td>
                <td class="mono">UtilisateurClient</td>
                <td class="mono">USERS GET /users/{{ '{id}' }}</td>
                <td>Publier un avis sur une activité</td>
                <td><span class="badge badge-success">Oui</span></td>
              </tr>
              <tr>
                <td><strong>flight-service</strong></td>
                <td class="mono">UserClient</td>
                <td class="mono">USERS GET /internal/users/{{ '{id}' }}</td>
                <td>Créer une compagnie aérienne</td>
                <td><span class="badge badge-neutral">Non (interne)</span></td>
              </tr>
              <tr>
                <td><strong>hebergement-service</strong></td>
                <td class="mono">UserClient</td>
                <td class="mono">USERS GET /internal/users/{{ '{id}' }}</td>
                <td>Créer un hébergement ou une réservation</td>
                <td><span class="badge badge-neutral">Non (interne)</span></td>
              </tr>
              <tr>
                <td><strong>transport-service</strong></td>
                <td class="mono">UserClient</td>
                <td class="mono">USERS GET /internal/users/{{ '{id}' }}</td>
                <td>Créer un véhicule (si partenaireId != null)</td>
                <td><span class="badge badge-neutral">Non (interne)</span></td>
              </tr>
              <tr>
                <td><strong>payment-service</strong></td>
                <td class="mono">ReservationVolClient</td>
                <td class="mono">flight-service GET / PUT /api/reservations/{{ '{id}' }}</td>
                <td>Créer paiement / Confirmer / Valider remboursement</td>
                <td><span class="badge badge-success">Oui</span></td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Async matrix -->
      <div class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Matrice des communications asynchrones (RabbitMQ)</h2>
            <p class="card-desc">Exchanges, routing keys et queues consommées dans <code class="mono">notification-service</code> et <code class="mono">destination-service</code></p>
          </div>
          <span class="badge badge-async">ASYNC</span>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Producteur</th>
                <th>Exchange / Queue</th>
                <th>Routing Key</th>
                <th>Consommateur</th>
                <th>Effet</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td><strong>user-service</strong></td>
                <td class="mono">queue: userQueue</td>
                <td class="mono">userQueue</td>
                <td>notification-service (UserConsumer)</td>
                <td>Log stdout (inscription user/partenaire)</td>
              </tr>
              <tr>
                <td><strong>user-service</strong></td>
                <td class="mono">exchange: destination.events</td>
                <td class="mono">user.deleted</td>
                <td>destination-service (UserDeletedListener)</td>
                <td>Supprime favoris &amp; anonymise avis</td>
              </tr>
              <tr>
                <td><strong>destination-service</strong></td>
                <td class="mono">exchange: destination.events</td>
                <td class="mono">review.posted</td>
                <td>notification-service (ReviewPostedListener)</td>
                <td>Log stdout (avis publié)</td>
              </tr>
              <tr>
                <td><strong>flight-service</strong></td>
                <td class="mono">exchange: travelmate.events</td>
                <td class="mono">reservation.* / vol.* / compagnie.suspendue</td>
                <td>notification-service (EvenementConsumer)</td>
                <td><strong>Persisté en MySQL</strong> (notification.queue)</td>
              </tr>
              <tr>
                <td><strong>hebergement-service</strong></td>
                <td class="mono">exchange: travelmate.events</td>
                <td class="mono">reservation.creee / confirmee / annulee</td>
                <td>notification-service (EvenementConsumer)</td>
                <td><strong>Persisté en MySQL</strong> (notification.queue)</td>
              </tr>
              <tr>
                <td><strong>transport-service</strong></td>
                <td class="mono">queue: transportQueue</td>
                <td class="mono">transportQueue</td>
                <td>notification-service (TransportConsumer)</td>
                <td>Log stdout (nouvelle réservation)</td>
              </tr>
              <tr>
                <td><strong>payment-service</strong></td>
                <td class="mono">queue: paiementQueue</td>
                <td class="mono">paiementQueue</td>
                <td>notification-service (PaiementConsumer)</td>
                <td>Log stdout (paiement / facture / remboursement)</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Backend discrepancies discovered during analysis -->
      <div class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">Points d'attention détectés dans l'analyse du Backend</h2>
            <p class="card-desc">Incohérences réelles repérées dans les services Spring Boot (utiles pour expliquer certains statuts 401 ou comportements inattendus)</p>
          </div>
          <span class="badge badge-warning">Diagnostic</span>
        </div>
        <ul class="flow-list">
          <li><span class="badge badge-danger">notification-service</span> Utilise encore un filtre HS256 legacy (<code>JwtAuthFilter</code>) au lieu de Keycloak RS256 : les tokens Keycloak retournent <code>401</code>. Un champ JWT HS256 dédié est disponible dans la fenêtre Auth.</li>
          <li><span class="badge badge-warning">user-service</span> <code>POST /api/auth/login</code> renvoie <code>UserResponse</code> sans JWT. De plus, <code>DELETE /api/admin/users/{{ '{id}' }}</code> ne publie pas l'événement <code>user.deleted</code> (seul <code>DELETE /api/users/{{ '{id}' }}</code> le publie).</li>
          <li><span class="badge badge-warning">flight-service</span> Dans <code>CompagnieService</code>, <code>PUT /api/compagnies/{{ '{id}' }}</code> suspend la compagnie et publie <code>COMPAGNIE_SUSPENDUE</code> au lieu de modifier les champs, tandis que <code>PUT .../suspendre</code> oublie de publier l'événement.</li>
          <li><span class="badge badge-warning">transport / destination</span> L'API Gateway autorise certains GET sans JWT (<code>/api/transports/vehicules</code>, <code>/api/transports/avis</code>, <code>/api/favoris</code>, <code>/api/avis</code>), mais les microservices exigent un JWT → <code>401</code> si non connecté.</li>
          <li><span class="badge badge-info">payment-service</span> Mappe les rôles Keycloak en minuscules (<code>VOYAGEUR</code> → <code>ROLE_user</code>, <code>ADMINISTRATEUR</code> → <code>ROLE_admin</code>) et exige le claim numérique <code>userId</code>.</li>
        </ul>
      </div>
    </div>
  `,
})
export class DashboardComponent {
  readonly config = inject(AppConfigService);
  private readonly http = inject(HttpClient);
  readonly pinging = signal(false);

  readonly services = signal<ServiceCard[]>([
    {
      name: 'User Service',
      route: '/users',
      port: ':8081',
      db: 'PostgreSQL (users_db)',
      prefix: '/api/auth, /api/users, /api/admin (StripPrefix=1)',
      pingPath: '/admin/users?page=0&size=1',
      authNote: 'Admin requis pour /api/admin/**, JWT requis pour /api/users/**',
      sync: ['BookingClient -> FLIGHT-SERVICE /internal/bookings/by-user/{id}'],
      async: ['Publie userQueue (inscription)', 'Publie destination.events/user.deleted (delete self/user)'],
    },
    {
      name: 'Destination Service',
      route: '/destinations',
      port: ':8085',
      db: 'MongoDB (destination_db)',
      prefix: '/api/destinations, /api/activites, /api/avis, /api/favoris',
      pingPath: '/destinations?page=0&size=1',
      authNote: 'GET destinations/activités public ; écriture ADMIN ; avis/favoris JWT',
      sync: ['OpenMeteoClient -> api.open-meteo.com', 'UtilisateurClient -> USERS /users/{id}'],
      async: ['Publie review.posted', 'Consomme user.deleted (anonymise avis & supprime favoris)'],
    },
    {
      name: 'Flight Service',
      route: '/flights',
      port: ':8082',
      db: 'MySQL (flight_db)',
      prefix: '/api/aeroports, /api/compagnies, /api/vols, /api/reservations',
      pingPath: '/aeroports',
      authNote: 'GET aéroports/compagnies public ; vols/réservations selon rôle',
      sync: ['UserClient -> USERS /internal/users/{id}', 'Expose /internal/bookings/by-user/{id}'],
      async: ['Publie travelmate.events (reservation.*, vol.*, compagnie.suspendue)'],
    },
    {
      name: 'Hébergement Service',
      route: '/hebergements',
      port: ':8083',
      db: 'PostgreSQL (travelmate_hebergement)',
      prefix: '/api/accommodations/**',
      pingPath: '/accommodations',
      authNote: 'GET hébergements/équipements public ; écriture PARTENAIRE / ADMIN',
      sync: ['UserClient -> USERS /internal/users/{id}'],
      async: ['Publie travelmate.events (reservation.creee / confirmee / annulee)'],
    },
    {
      name: 'Transport Service',
      route: '/transports',
      port: ':8084',
      db: 'MongoDB (transport_db)',
      prefix: '/api/transports/vehicules, /reservations, /avis',
      pingPath: '/transports/vehicules',
      authNote: 'JWT requis côté service même sur GET véhicules/avis',
      sync: ['UserClient -> USERS /internal/users/{id}'],
      async: ['Publie transportQueue (nouvelle réservation)'],
    },
    {
      name: 'Payment Service',
      route: '/payments',
      port: ':8086',
      db: 'PostgreSQL (payment_db)',
      prefix: '/api/payments, /invoices, /refunds',
      pingPath: '/payments',
      authNote: 'JWT obligatoire avec claim userId (VOYAGEUR -> ROLE_user)',
      sync: ['ReservationVolClient -> flight-service /api/reservations/**'],
      async: ['Publie paiementQueue (paiement, facture, remboursement)'],
    },
    {
      name: 'Notification Service',
      route: '/notifications',
      port: ':8087',
      db: 'MySQL (notification_db)',
      prefix: '/api/notifications/**',
      pingPath: '/notifications/non-lues/count',
      authNote: 'Attention : JWT HS256 legacy côté service (conflit Keycloak RS256)',
      sync: [],
      async: ['Consomme notification.queue (MySQL)', 'Consomme review-posted, user/transport/paiementQueue (logs)'],
    },
  ]);

  async pingOne(card: ServiceCard): Promise<void> {
    try {
      await firstValueFrom(this.http.get(this.config.url(card.pingPath)));
      this.updateCard(card.name, 'ok', '200 OK');
    } catch (err) {
      const msg = formatError(err);
      const code = msg.match(/HTTP (\d+)/)?.[1] || 'OFF';
      this.updateCard(card.name, 'err', code === '401' ? '401 (JWT)' : code === '403' ? '403 (Rôle)' : `ERR ${code}`);
    }
  }

  async pingAll(): Promise<void> {
    this.pinging.set(true);
    await Promise.all(this.services().map((c) => this.pingOne(c)));
    this.pinging.set(false);
  }

  private updateCard(name: string, status: 'ok' | 'err', statusText: string): void {
    this.services.update((list) =>
      list.map((c) => (c.name === name ? { ...c, status, statusText } : c))
    );
  }
}
