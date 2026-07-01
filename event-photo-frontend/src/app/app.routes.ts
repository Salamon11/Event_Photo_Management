import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { adminGuard } from './core/guards/admin.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'events', pathMatch: 'full' },

  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'auth/callback',
    loadComponent: () => import('./features/auth/oauth-callback/oauth-callback.component').then(m => m.OauthCallbackComponent)
  },
  {
    path: 'check-in',
    loadComponent: () => import('./features/auth/qr-scan/qr-scan.component').then(m => m.QrScanComponent)
  },

  {
    path: 'events',
    canActivate: [authGuard],
    loadComponent: () => import('./features/events/event-list/event-list.component').then(m => m.EventListComponent)
  },
  {
    path: 'events/new',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/events/event-form/event-form.component').then(m => m.EventFormComponent)
  },
  {
    path: 'events/:id/edit',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/events/event-form/event-form.component').then(m => m.EventFormComponent)
  },
  {
    path: 'events/:id',
    canActivate: [authGuard],
    loadComponent: () => import('./features/events/event-detail/event-detail.component').then(m => m.EventDetailComponent)
  },

  { path: '**', redirectTo: 'events' }
];
