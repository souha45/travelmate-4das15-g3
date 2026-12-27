# TravelMate — Frontend Angular

Application Angular 21 (standalone) permettant de tester simplement les **7 microservices** TravelMate :
- **CRUD** complet sur chaque entité
- **Communications synchrones** (OpenFeign / Open-Meteo)
- **Communications asynchrones** (RabbitMQ) via le journal HTTP en bas de l'écran

## Microservices couverts
| Service | Route UI | Port | Prefix Gateway (`:8088`) |
|---|---|---|---|
| Dashboard & Hub Sync/Async | `/dashboard` | `:8088` | Vue d'ensemble + diagnostic |
| User Service | `/users` | `:8081` | `/api/auth`, `/api/users`, `/api/admin` |
| Destination Service | `/destinations` | `:8085` | `/api/destinations`, `/api/activites`, `/api/avis`, `/api/favoris` |
| Flight Service | `/flights` | `:8082` | `/api/aeroports`, `/api/compagnies`, `/api/vols`, `/api/reservations` |
| Hébergement Service | `/hebergements` | `:8083` | `/api/accommodations/**` |
| Transport Service | `/transports` | `:8084` | `/api/transports/vehicules`, `/reservations`, `/avis` |
| Payment Service | `/payments` | `:8086` | `/api/payments`, `/invoices`, `/refunds` |
| Notification Service | `/notifications` | `:8087` | `/api/notifications/**` |

## Développement local
```bash
cd Frontend
npm install
npm start
```
L'application démarre sur `http://localhost:4200` avec `proxy.conf.json` (redirige `/api`, `/docs` vers `http://localhost:8088` et `/keycloak` vers `http://localhost:8089`).

## Authentification
Cliquez sur **Connexion / JWT** dans la barre supérieure :
1. **Keycloak Token** : utilisez les utilisateurs du realm `TravelMate` (`islem`, `souha`, `ghofrane`) avec le client `gateway` (et son `client_secret`).
2. **Coller JWT** : collez directement un Bearer token Keycloak (+ un token HS256 optionnel pour `notification-service`).

## Dockerisation

### 1. Build manuel de l'image
```bash
cd Frontend
docker build -t travelmate-frontend:latest .
```

### 2. Lancement avec Docker Compose (connecté au réseau du Backend)
Assurez-vous d'abord que `Backend/docker-compose.yml` est démarré (crée le réseau `backend_default`), puis :
```bash
cd Frontend
docker compose up --build -d
```
L'application sera accessible sur **http://localhost:4200**. Nginx redirige automatiquement `/api/` et `/docs/` vers `http://api-gateway:8088`, et `/keycloak/` vers `http://keycloak:8080`.

> Si le nom du réseau créé par `Backend/docker-compose.yml` diffère (vérifiez avec `docker network ls`), mettez à jour `backend_default` dans `Frontend/docker-compose.yml`.

## Remarque sur les incohérences Backend détectées
- **`notification-service`** : utilise encore un filtre JWT HS256 legacy au lieu de Keycloak RS256 (`401` avec un token Keycloak).
- **`user-service`** : `POST /api/auth/login` ne renvoie pas de JWT ; `DELETE /api/admin/users/{id}` ne publie pas `user.deleted`.
- **`flight-service`** : `PUT /api/compagnies/{id}` suspend la compagnie et publie `COMPAGNIE_SUSPENDUE` au lieu de la modifier ; `PUT .../suspendre` ne publie pas l'événement.
- **`transport-service` / `destination-service`** : certains GET publics côté Gateway exigent un JWT côté microservice.
