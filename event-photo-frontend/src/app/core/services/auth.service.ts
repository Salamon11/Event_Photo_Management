import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { User } from '../models/user.model';

const TOKEN_KEY = 'epm_token';
const USER_KEY = 'epm_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  /** Reactive signal so components can react to login state changes. */
  currentUser = signal<User | null>(this.readStoredUser());

  constructor(private http: HttpClient, private router: Router) {}

  /** Step 1: called before redirecting to Google, to preserve the scanned QR token. */
  initQrLogin(qrToken: string): Observable<void> {
    return this.http.post<void>(`${environment.authInitUrl}?token=${encodeURIComponent(qrToken)}`, {}, {
      withCredentials: true
    });
  }

  /** Redirects the browser to the backend's Google OAuth2 authorization endpoint. */
  redirectToGoogleLogin(): void {
    window.location.href = environment.oauthAuthorizationUrl;
  }

  /** Called by the OAuth callback component once the backend redirects back with a JWT. */
  storeToken(token: string): void {
    localStorage.setItem(TOKEN_KEY, token);
  }

  fetchCurrentUser(): Observable<User> {
    return this.http.get<User>(`${environment.apiBaseUrl}/auth/me`).pipe(
      tap((user) => {
        localStorage.setItem(USER_KEY, JSON.stringify(user));
        this.currentUser.set(user);
      })
    );
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  isAdmin(): boolean {
    return this.currentUser()?.role === 'ADMIN';
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.currentUser.set(null);
    this.router.navigate(['/login']);
  }

  private readStoredUser(): User | null {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) as User : null;
  }
}
