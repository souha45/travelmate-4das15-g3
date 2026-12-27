import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'dashboard',
    loadComponent: () =>
      import('./pages/dashboard/dashboard.component').then((m) => m.DashboardComponent),
  },
  {
    path: 'users',
    loadComponent: () =>
      import('./pages/users/users.component').then((m) => m.UsersComponent),
  },
  {
    path: 'destinations',
    loadComponent: () =>
      import('./pages/destinations/destinations.component').then((m) => m.DestinationsComponent),
  },
  {
    path: 'flights',
    loadComponent: () =>
      import('./pages/flights/flights.component').then((m) => m.FlightsComponent),
  },
  {
    path: 'hebergements',
    loadComponent: () =>
      import('./pages/hebergements/hebergements.component').then((m) => m.HebergementsComponent),
  },
  {
    path: 'transports',
    loadComponent: () =>
      import('./pages/transports/transports.component').then((m) => m.TransportsComponent),
  },
  {
    path: 'payments',
    loadComponent: () =>
      import('./pages/payments/payments.component').then((m) => m.PaymentsComponent),
  },
  {
    path: 'notifications',
    loadComponent: () =>
      import('./pages/notifications/notifications.component').then((m) => m.NotificationsComponent),
  },
  { path: '**', redirectTo: 'dashboard' },
];
