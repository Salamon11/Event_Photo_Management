import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatChipsModule } from '@angular/material/chips';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog } from '@angular/material/dialog';
import { debounceTime, Subject } from 'rxjs';
import { DashboardService } from '../../../core/services/dashboard.service';
import { EventService } from '../../../core/services/event.service';
import { GuestService } from '../../../core/services/guest.service';
import { PhotoService } from '../../../core/services/photo.service';
import { DashboardStats } from '../../../core/models/dashboard.model';
import { Event } from '../../../core/models/event.model';
import { GuestRegistration } from '../../../core/models/guest.model';
import { Photo } from '../../../core/models/photo.model';
import { AuthImageComponent } from '../../../shared/components/auth-image/auth-image.component';
import { PhotoPreviewDialogComponent } from '../../../shared/components/photo-preview-dialog/photo-preview-dialog.component';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [
    CommonModule, RouterModule, FormsModule, MatCardModule, MatButtonModule,
    MatIconModule, MatProgressSpinnerModule, MatTableModule, MatTabsModule,
    MatFormFieldModule, MatInputModule, MatPaginatorModule, MatChipsModule,
    AuthImageComponent
  ],
  templateUrl: './admin-dashboard.component.html',
  styleUrl: './admin-dashboard.component.scss'
})
export class AdminDashboardComponent implements OnInit {
  stats: DashboardStats | null = null;
  events: Event[] = [];
  guests: GuestRegistration[] = [];
  photos: Photo[] = [];
  loading = true;

  guestSearch = '';
  photoSearch = '';
  guestPage = 0;
  photoPage = 0;
  guestTotal = 0;
  photoTotal = 0;
  pageSize = 10;

  guestColumns = ['guestName', 'email', 'eventName', 'registeredAt'];
  eventColumns = ['eventName', 'eventDate', 'venue', 'actions'];

  private guestSearch$ = new Subject<string>();
  private photoSearch$ = new Subject<string>();

  constructor(
    private dashboardService: DashboardService,
    private eventService: EventService,
    private guestService: GuestService,
    private photoService: PhotoService,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.guestSearch$.pipe(debounceTime(400)).subscribe(term => {
      this.guestSearch = term;
      this.guestPage = 0;
      this.loadGuests();
    });
    this.photoSearch$.pipe(debounceTime(400)).subscribe(term => {
      this.photoSearch = term;
      this.photoPage = 0;
      this.loadPhotos();
    });

    this.dashboardService.getAdminStats().subscribe({
      next: (stats) => this.stats = stats,
      error: () => this.snackBar.open('Failed to load stats', 'Close', { duration: 3000 })
    });

    this.eventService.getAllEvents().subscribe({
      next: (events) => {
        this.events = events.sort((a, b) => b.eventDate.localeCompare(a.eventDate));
        this.loading = false;
      },
      error: () => this.loading = false
    });

    this.loadGuests();
    this.loadPhotos();
  }

  loadGuests(): void {
    this.guestService.getAllGuests(this.guestSearch, this.guestPage, this.pageSize).subscribe({
      next: (res) => {
        this.guests = res.content;
        this.guestTotal = res.totalElements;
      }
    });
  }

  loadPhotos(): void {
    this.photoService.getAllPhotos(this.photoSearch, this.photoPage, this.pageSize).subscribe({
      next: (res) => {
        this.photos = res.content;
        this.photoTotal = res.totalElements;
      }
    });
  }

  onGuestSearch(term: string): void { this.guestSearch$.next(term); }
  onPhotoSearch(term: string): void { this.photoSearch$.next(term); }

  onGuestPageChange(e: PageEvent): void {
    this.guestPage = e.pageIndex;
    this.pageSize = e.pageSize;
    this.loadGuests();
  }

  onPhotoPageChange(e: PageEvent): void {
    this.photoPage = e.pageIndex;
    this.pageSize = e.pageSize;
    this.loadPhotos();
  }

  openPreview(photo: Photo): void {
    this.dialog.open(PhotoPreviewDialogComponent, {
      data: { photo, photos: this.photos },
      maxWidth: '95vw',
      maxHeight: '95vh',
      panelClass: 'photo-preview-panel'
    });
  }

  deletePhoto(photo: Photo): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Delete Photo', message: `Delete "${photo.originalFileName}"?` }
    });
    dialogRef.afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.photoService.deletePhoto(photo.photoId).subscribe({
        next: () => {
          this.photos = this.photos.filter(p => p.photoId !== photo.photoId);
          this.photoTotal--;
          if (this.stats) this.stats.totalPhotos--;
          this.snackBar.open('Photo deleted', 'Close', { duration: 3000 });
        },
        error: () => this.snackBar.open('Delete failed', 'Close', { duration: 3000 })
      });
    });
  }
}
