import { Injectable, signal } from '@angular/core';

export interface ApiLogEntry {
  id: number;
  time: string;
  method: string;
  url: string;
  service: string;
  status: number;
  ok: boolean;
  durationMs: number;
  requestBody?: unknown;
  responseBody?: unknown;
  syncTags: string[];
  asyncTags: string[];
}

interface CommRule {
  method: string;
  pattern: RegExp;
  service: string;
  sync: string[];
  async: string[];
}

const COMM_RULES: CommRule[] = [
  // User Service
  {
    method: 'POST',
    pattern: /\/auth\/register$/,
    service: 'user-service',
    sync: [],
    async: ['RabbitMQ -> queue "userQueue" (nouvel inscrit / partenaire)'],
  },
  {
    method: 'DELETE',
    pattern: /\/users\/\d+$/,
    service: 'user-service',
    sync: ['Feign -> FLIGHT-SERVICE GET /internal/bookings/by-user/{id}'],
    async: ['RabbitMQ -> exchange "destination.events" key "user.deleted" -> destination-service'],
  },
  {
    method: 'DELETE',
    pattern: /\/admin\/users\/\d+$/,
    service: 'user-service',
    sync: ['Feign -> FLIGHT-SERVICE GET /internal/bookings/by-user/{id}'],
    async: ['Attention: ne publie PAS user.deleted (quirk backend)'],
  },
  // Destination Service
  {
    method: 'GET',
    pattern: /\/destinations\/[^/]+\/meteo$/,
    service: 'destination-service',
    sync: ['Feign -> https://api.open-meteo.com/v1/forecast (cache 30 min)'],
    async: [],
  },
  {
    method: 'POST',
    pattern: /\/activites\/[^/]+\/avis$/,
    service: 'destination-service',
    sync: ['Feign -> USERS GET /users/{id} (JWT transmis)'],
    async: ['RabbitMQ -> exchange "destination.events" key "review.posted" -> notification-service'],
  },
  // Flight Service
  {
    method: 'POST',
    pattern: /\/compagnies$/,
    service: 'flight-service',
    sync: ['Feign -> USERS GET /internal/users/{partenaireId}'],
    async: [],
  },
  {
    method: 'PUT',
    pattern: /\/compagnies\/\d+$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "compagnie.suspendue" (bug backend: modifier suspend)'],
  },
  {
    method: 'PUT',
    pattern: /\/vols\/\d+\/retarder$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "vol.retarde" -> notification.queue'],
  },
  {
    method: 'PUT',
    pattern: /\/vols\/\d+\/annuler$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "vol.annule" -> notification.queue'],
  },
  {
    method: 'POST',
    pattern: /\/reservations$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "reservation.creee" -> notification.queue'],
  },
  {
    method: 'PUT',
    pattern: /\/reservations\/\d+\/confirmer$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "reservation.confirmee" -> notification.queue'],
  },
  {
    method: 'PUT',
    pattern: /\/reservations\/\d+\/annuler$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "reservation.annulee" -> notification.queue'],
  },
  {
    method: 'PUT',
    pattern: /\/reservations\/\d+\/expirer$/,
    service: 'flight-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "reservation.expiree" -> notification.queue'],
  },
  // Hebergement Service
  {
    method: 'POST',
    pattern: /\/accommodations$/,
    service: 'hebergement-service',
    sync: ['Feign -> USERS GET /internal/users/{partenaireId}'],
    async: [],
  },
  {
    method: 'POST',
    pattern: /\/accommodations\/reservations\/chambres\/\d+$/,
    service: 'hebergement-service',
    sync: ['Feign -> USERS GET /internal/users/{userId}'],
    async: ['RabbitMQ -> "travelmate.events" key "reservation.creee" -> notification.queue'],
  },
  {
    method: 'PUT',
    pattern: /\/accommodations\/reservations\/\d+\/statut/,
    service: 'hebergement-service',
    sync: [],
    async: ['RabbitMQ -> "travelmate.events" key "reservation.confirmee|annulee" -> notification.queue'],
  },
  // Transport Service
  {
    method: 'POST',
    pattern: /\/transports\/vehicules$/,
    service: 'transport-service',
    sync: ['Feign -> USERS GET /internal/users/{partenaireId}'],
    async: [],
  },
  {
    method: 'POST',
    pattern: /\/transports\/reservations\/[^/]+$/,
    service: 'transport-service',
    sync: [],
    async: ['RabbitMQ -> queue "transportQueue" -> notification-service'],
  },
  // Payment Service
  {
    method: 'POST',
    pattern: /\/payments$/,
    service: 'payment-service',
    sync: ['Feign -> flight-service GET /api/reservations/{id} (JWT transmis)'],
    async: ['RabbitMQ -> queue "paiementQueue" -> notification-service'],
  },
  {
    method: 'PUT',
    pattern: /\/payments\/confirmer\/\d+$/,
    service: 'payment-service',
    sync: ['Feign -> flight-service PUT /api/reservations/{id}/confirmer (JWT transmis)'],
    async: ['RabbitMQ -> queue "paiementQueue" -> notification-service'],
  },
  {
    method: 'POST',
    pattern: /\/payments\/invoices$/,
    service: 'payment-service',
    sync: [],
    async: ['RabbitMQ -> queue "paiementQueue" -> notification-service'],
  },
  {
    method: 'POST',
    pattern: /\/payments\/refunds$/,
    service: 'payment-service',
    sync: [],
    async: ['RabbitMQ -> queue "paiementQueue" -> notification-service'],
  },
  {
    method: 'PUT',
    pattern: /\/payments\/refunds\/\d+\/valider$/,
    service: 'payment-service',
    sync: ['Feign -> flight-service PUT /api/reservations/{id}/annuler (JWT transmis)'],
    async: ['RabbitMQ -> queue "paiementQueue" -> notification-service'],
  },
  {
    method: 'PUT',
    pattern: /\/payments\/refunds\/\d+\/refuser$/,
    service: 'payment-service',
    sync: [],
    async: ['RabbitMQ -> queue "paiementQueue" -> notification-service'],
  },
];

function detectService(url: string): string {
  if (url.includes('/keycloak/')) return 'keycloak';
  if (url.includes('/auth/') || url.includes('/users') || url.includes('/admin/')) return 'user-service';
  if (url.includes('/destinations') || url.includes('/activites') || url.includes('/api/avis') || url.includes('/favoris')) return 'destination-service';
  if (url.includes('/aeroports') || url.includes('/compagnies') || url.includes('/vols') || /\/api\/reservations/.test(url)) return 'flight-service';
  if (url.includes('/accommodations')) return 'hebergement-service';
  if (url.includes('/transports/')) return 'transport-service';
  if (url.includes('/payments')) return 'payment-service';
  if (url.includes('/notifications')) return 'notification-service';
  return 'gateway';
}

@Injectable({ providedIn: 'root' })
export class ApiLogService {
  private seq = 1;
  readonly entries = signal<ApiLogEntry[]>([]);
  readonly drawerOpen = signal<boolean>(false);

  add(partial: Omit<ApiLogEntry, 'id' | 'time' | 'service' | 'syncTags' | 'asyncTags'>): void {
    const cleanUrl = partial.url.split('?')[0];
    const match = COMM_RULES.find(
      (r) => r.method === partial.method && r.pattern.test(cleanUrl)
    );
    const entry: ApiLogEntry = {
      ...partial,
      id: this.seq++,
      time: new Date().toLocaleTimeString('fr-FR', { hour12: false }),
      service: match?.service || detectService(partial.url),
      syncTags: match?.sync || [],
      asyncTags: match?.async || [],
    };
    this.entries.update((list) => [entry, ...list].slice(0, 60));
  }

  clear(): void {
    this.entries.set([]);
  }

  toggleDrawer(): void {
    this.drawerOpen.update((v) => !v);
  }
}
