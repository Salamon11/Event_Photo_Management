import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { adminGuard } from './core/guards/admin.guard';
import { guestGuard } from './core/guards/guest.guard';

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
    path: 'dashboard/admin',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/dashboard/admin-dashboard/admin-dashboard.component').then(m => m.AdminDashboardComponent)
  },
  {
    path: 'dashboard/guest',
    canActivate: [authGuard, guestGuard],
    loadComponent: () => import('./features/dashboard/guest-dashboard/guest-dashboard.component').then(m => m.GuestDashboardComponent)
  },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./features/dashboard/dashboard-redirect.component').then(m => m.DashboardRedirectComponent)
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
    path: 'events/:eventId/photos/upload',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/photos/photo-upload/photo-upload.component').then(m => m.PhotoUploadComponent)
  },
  {
    path: 'events/:eventId/photos',
    canActivate: [authGuard],
    loadComponent: () => import('./features/photos/photo-gallery/photo-gallery.component').then(m => m.PhotoGalleryComponent)
  },
  {
    path: 'events/:id',
    canActivate: [authGuard],
    loadComponent: () => import('./features/events/event-detail/event-detail.component').then(m => m.EventDetailComponent)
  },
  {
    path: 'face-registration',
    canActivate: [authGuard],
    loadChildren: () => import('./features/face-registration/face-registration.module').then(m => m.FaceRegistrationModule)
  },

  { path: '**', redirectTo: 'events' }
];
