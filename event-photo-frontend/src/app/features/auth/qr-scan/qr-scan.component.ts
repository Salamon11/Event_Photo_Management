import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../../core/services/auth.service';

/**
 * This is the page the QR code URL points to: {frontend}/check-in?token=xxxx
 * It stashes the token with the backend, then kicks off Google Sign-In.
 */
@Component({
  selector: 'app-qr-scan',
  standalone: true,
  imports: [CommonModule, MatCardModule, MatButtonModule, MatProgressSpinnerModule, MatIconModule],
  templateUrl: './qr-scan.component.html',
  styleUrl: './qr-scan.component.scss'
})
export class QrScanComponent implements OnInit {
  loading = true;
  error: string | null = null;
  token: string | null = null;

  constructor(private route: ActivatedRoute, private authService: AuthService) {}

  ngOnInit(): void {
    this.token = this.route.snapshot.queryParamMap.get('token');

    if (!this.token) {
      this.loading = false;
      this.error = 'Missing or invalid QR code link.';
      return;
    }

    this.authService.initQrLogin(this.token).subscribe({
      next: () => this.authService.redirectToGoogleLogin(),
      error: () => {
        this.loading = false;
        this.error = 'This QR code could not be verified. It may have expired.';
      }
    });
  }

  retryManualLogin(): void {
    this.authService.redirectToGoogleLogin();
  }
}
