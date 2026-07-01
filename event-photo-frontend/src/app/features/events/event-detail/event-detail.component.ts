import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Event } from '../../../core/models/event.model';
import { EventService } from '../../../core/services/event.service';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-event-detail',
  standalone: true,
  imports: [
    CommonModule, RouterModule, MatCardModule, MatButtonModule,
    MatIconModule, MatProgressSpinnerModule
  ],
  templateUrl: './event-detail.component.html',
  styleUrl: './event-detail.component.scss'
})
export class EventDetailComponent implements OnInit {
  event: Event | null = null;
  loading = true;
  errorMessage: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private eventService: EventService,
    public authService: AuthService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    const eventId = this.route.snapshot.paramMap.get('id');
    if (!eventId) return;

    this.eventService.getEventById(eventId).subscribe({
      next: (event) => {
        this.event = event;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Event not found.';
        this.loading = false;
      }
    });
  }

  downloadQr(): void {
    if (!this.event?.qrCodeUrl) return;
    const link = document.createElement('a');
    link.href = this.event.qrCodeUrl;
    link.download = `${this.event.eventName.replace(/\s+/g, '_')}_QR.png`;
    link.click();
  }

  regenerateQr(): void {
    if (!this.event) return;
    this.eventService.regenerateQr(this.event.eventId).subscribe({
      next: (qr) => {
        if (this.event) {
          this.event.qrCodeUrl = qr.qrImageBase64;
          this.event.checkInUrl = qr.checkInUrl;
        }
        this.snackBar.open('QR code regenerated. The old code is now invalid.', 'Close', { duration: 4000 });
      },
      error: () => this.snackBar.open('Failed to regenerate QR code', 'Close', { duration: 3000 })
    });
  }
}
