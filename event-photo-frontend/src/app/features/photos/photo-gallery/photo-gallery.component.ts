import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatMenuModule } from '@angular/material/menu';
import { MatChipsModule } from '@angular/material/chips';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { debounceTime, Subject } from 'rxjs';
import { EventService } from '../../../core/services/event.service';
import { PhotoService } from '../../../core/services/photo.service';
import { GuestService } from '../../../core/services/guest.service';
import { AuthService } from '../../../core/services/auth.service';
import { Event } from '../../../core/models/event.model';
import { Photo } from '../../../core/models/photo.model';
import { GuestRegistration } from '../../../core/models/guest.model';
import { AuthImageComponent } from '../../../shared/components/auth-image/auth-image.component';
import { PhotoPreviewDialogComponent } from '../../../shared/components/photo-preview-dialog/photo-preview-dialog.component';
import { TagGuestsDialogComponent } from '../../../shared/components/tag-guests-dialog/tag-guests-dialog.component';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-photo-gallery',
  standalone: true,
  imports: [
    CommonModule, FormsModule, RouterModule, MatCardModule, MatButtonModule,
    MatIconModule, MatFormFieldModule, MatInputModule, MatProgressSpinnerModule,
    MatPaginatorModule, MatMenuModule, MatChipsModule, AuthImageComponent
  ],
  templateUrl: './photo-gallery.component.html',
  styleUrl: './photo-gallery.component.scss'
})
export class PhotoGalleryComponent implements OnInit {
  event: Event | null = null;
  photos: Photo[] = [];
  eventGuests: GuestRegistration[] = [];
  loading = true;
  loadingPhotos = false;
  errorMessage: string | null = null;
  searchTerm = '';
  page = 0;
  pageSize = 20;
  totalElements = 0;

  private searchSubject = new Subject<string>();

  constructor(
    private route: ActivatedRoute,
    private eventService: EventService,
    private photoService: PhotoService,
    private guestService: GuestService,
    public authService: AuthService,
    private dialog: MatDialog,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    const eventId = this.route.snapshot.paramMap.get('eventId');
    if (!eventId) return;

    this.searchSubject.pipe(debounceTime(400)).subscribe(term => {
      this.searchTerm = term;
      this.page = 0;
      this.loadPhotos(eventId);
    });

    this.eventService.getEventById(eventId).subscribe({
      next: (event) => {
        this.event = event;
        this.loading = false;
        this.loadPhotos(eventId);
        if (this.authService.isAdmin()) {
          this.loadGuests(eventId);
        }
      },
      error: () => {
        this.errorMessage = 'Event not found.';
        this.loading = false;
      }
    });
  }

  onSearchChange(term: string): void {
    this.searchSubject.next(term);
  }

  onPageChange(event: PageEvent): void {
    this.page = event.pageIndex;
    this.pageSize = event.pageSize;
    if (this.event) {
      this.loadPhotos(this.event.eventId);
    }
  }

  loadPhotos(eventId: string): void {
    this.loadingPhotos = true;
    this.photoService.getEventPhotos(eventId, this.searchTerm, this.page, this.pageSize).subscribe({
      next: (response) => {
        this.photos = response.content;
        this.totalElements = response.totalElements;
        this.loadingPhotos = false;
      },
      error: () => {
        this.loadingPhotos = false;
        this.snackBar.open('Failed to load photos', 'Close', { duration: 3000 });
      }
    });
  }

  loadGuests(eventId: string): void {
    this.guestService.getEventGuests(eventId, '', 0, 500).subscribe({
      next: (response) => this.eventGuests = response.content,
      error: () => {}
    });
  }

  openPreview(photo: Photo): void {
    this.dialog.open(PhotoPreviewDialogComponent, {
      data: { photo, photos: this.photos },
      maxWidth: '95vw',
      maxHeight: '95vh',
      panelClass: 'photo-preview-panel'
    });
  }

  downloadPhoto(photo: Photo, event: MouseEvent): void {
    event.stopPropagation();
    this.photoService.downloadPhoto(photo.photoId, photo.originalFileName);
  }

  tagGuests(photo: Photo, event: MouseEvent): void {
    event.stopPropagation();
    const dialogRef = this.dialog.open(TagGuestsDialogComponent, {
      width: '420px',
      data: {
        guests: this.eventGuests,
        selectedUserIds: photo.taggedGuests.map(g => g.userId)
      }
    });

    dialogRef.afterClosed().subscribe((userIds: string[] | undefined) => {
      if (!userIds?.length) return;
      this.photoService.tagGuests(photo.photoId, { userIds }).subscribe({
        next: (updated) => {
          this.photos = this.photos.map(p => p.photoId === updated.photoId ? updated : p);
          this.snackBar.open('Guests tagged successfully', 'Close', { duration: 3000 });
        },
        error: () => this.snackBar.open('Failed to tag guests', 'Close', { duration: 3000 })
      });
    });
  }

  deletePhoto(photo: Photo, event: MouseEvent): void {
    event.stopPropagation();
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Photo',
        message: `Delete "${photo.originalFileName}"? This cannot be undone.`
      }
    });

    dialogRef.afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.photoService.deletePhoto(photo.photoId).subscribe({
        next: () => {
          this.photos = this.photos.filter(p => p.photoId !== photo.photoId);
          this.totalElements--;
          this.snackBar.open('Photo deleted', 'Close', { duration: 3000 });
        },
        error: () => this.snackBar.open('Failed to delete photo', 'Close', { duration: 3000 })
      });
    });
  }
}
