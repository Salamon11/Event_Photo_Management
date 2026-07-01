import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatCardModule } from '@angular/material/card';
import { AuthService } from '../../../core/services/auth.service';

/**
 * Landing page for the redirect_uri configured as:
 * {frontend}/auth/callback?token=JWT&eventId=optional
 */
@Component({
  selector: 'app-oauth-callback',
  standalone: true,
  imports: [CommonModule, MatProgressSpinnerModule, MatCardModule],
  templateUrl: './oauth-callback.component.html',
  styleUrl: './oauth-callback.component.scss'
})
export class OauthCallbackComponent implements OnInit {
  error: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    const token = this.route.snapshot.queryParamMap.get('token');
    const eventId = this.route.snapshot.queryParamMap.get('eventId');

    if (!token) {
      this.error = 'Login failed. No authentication token was received.';
      return;
    }

    this.authService.storeToken(token);

    this.authService.fetchCurrentUser().subscribe({
      next: () => {
        const destination = eventId ? `/events/${eventId}` : '/events';
        this.router.navigateByUrl(destination, { replaceUrl: true });
      },
      error: () => {
        this.error = 'We could not load your profile. Please try signing in again.';
      }
    });
  }
}
