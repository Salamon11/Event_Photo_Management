import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog } from '@angular/material/dialog';
import { Event } from '../../../core/models/event.model';
import { EventService } from '../../../core/services/event.service';
import { AuthService } from '../../../core/services/auth.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-event-list',
  standalone: true,
  imports: [
    CommonModule, RouterModule, MatCardModule, MatButtonModule,
    MatIconModule, MatProgressSpinnerModule, MatChipsModule
  ],
  templateUrl: './event-list.component.html',
  styleUrl: './event-list.component.scss'
})
export class EventListComponent implements OnInit {
  events: Event[] = [];
  loading = true;
  errorMessage: string | null = null;

  constructor(
    private eventService: EventService,
    public authService: AuthService,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.loadEvents();
  }

  loadEvents(): void {
    this.loading = true;
    this.eventService.getAllEvents().subscribe({
      next: (events) => {
        this.events = events.sort((a, b) => a.eventDate.localeCompare(b.eventDate));
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Failed to load events. Please try again.';
        this.loading = false;
      }
    });
  }

  deleteEvent(event: Event, evt: MouseEvent): void {
    evt.stopPropagation();
    evt.preventDefault();

    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Event',
        message: `Are you sure you want to delete "${event.eventName}"? This cannot be undone.`
      }
    });

    dialogRef.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;

      this.eventService.deleteEvent(event.eventId).subscribe({
        next: () => {
          this.events = this.events.filter(e => e.eventId !== event.eventId);
          this.snackBar.open('Event deleted', 'Close', { duration: 3000 });
        },
        error: () => this.snackBar.open('Failed to delete event', 'Close', { duration: 3000 })
      });
    });
  }
}
