import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatChipsModule } from '@angular/material/chips';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog } from '@angular/material/dialog';
import { debounceTime, Subject } from 'rxjs';
import { DashboardService } from '../../../core/services/dashboard.service';
import { PhotoService } from '../../../core/services/photo.service';
import { AuthService } from '../../../core/services/auth.service';
import { GuestDashboard } from '../../../core/models/dashboard.model';
import { Photo } from '../../../core/models/photo.model';
import { AuthImageComponent } from '../../../shared/components/auth-image/auth-image.component';
import { PhotoPreviewDialogComponent } from '../../../shared/components/photo-preview-dialog/photo-preview-dialog.component';

@Component({
  selector: 'app-guest-dashboard',
  standalone: true,
  imports: [
    CommonModule, FormsModule, RouterModule, MatCardModule, MatButtonModule,
    MatIconModule, MatProgressSpinnerModule, MatFormFieldModule, MatInputModule,
    MatPaginatorModule, MatChipsModule, AuthImageComponent
  ],
  templateUrl: './guest-dashboard.component.html',
  styleUrl: './guest-dashboard.component.scss'
})
export class GuestDashboardComponent implements OnInit {
  dashboard: GuestDashboard | null = null;
  photos: Photo[] = [];
  loading = true;
  searchTerm = '';
  page = 0;
  pageSize = 12;
  totalPhotos = 0;

  private searchSubject = new Subject<string>();

  constructor(
    public authService: AuthService,
    private dashboardService: DashboardService,
    private photoService: PhotoService,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.searchSubject.pipe(debounceTime(400)).subscribe(term => {
      this.searchTerm = term;
      this.page = 0;
      this.loadDashboard();
    });
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.loading = true;
    this.dashboardService.getGuestDashboard(this.searchTerm, this.page, this.pageSize).subscribe({
      next: (data) => {
        this.dashboard = data;
        this.photos = data.taggedPhotos;
        this.totalPhotos = data.totalTaggedPhotos;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snackBar.open('Failed to load dashboard', 'Close', { duration: 3000 });
      }
    });
  }

  onSearchChange(term: string): void {
    this.searchSubject.next(term);
  }

  onPageChange(event: PageEvent): void {
    this.page = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadDashboard();
  }

  openPreview(photo: Photo): void {
    this.dialog.open(PhotoPreviewDialogComponent, {
      data: { photo, photos: this.photos },
      maxWidth: '95vw',
      maxHeight: '95vh',
      panelClass: 'photo-preview-panel'
    });
  }

  downloadPhoto(photo: Photo): void {
    this.photoService.downloadPhoto(photo.photoId, photo.originalFileName);
  }
}
