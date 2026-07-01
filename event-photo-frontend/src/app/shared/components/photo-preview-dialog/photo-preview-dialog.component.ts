import { Component, Inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Photo } from '../../../core/models/photo.model';
import { PhotoService } from '../../../core/services/photo.service';
import { AuthImageComponent } from '../auth-image/auth-image.component';

export interface PhotoPreviewDialogData {
  photo: Photo;
  photos: Photo[];
}

@Component({
  selector: 'app-photo-preview-dialog',
  standalone: true,
  imports: [CommonModule, MatDialogModule, MatButtonModule, MatIconModule, MatProgressSpinnerModule, AuthImageComponent],
  template: `
    <div class="preview-container">
      <button mat-icon-button class="close-btn" (click)="dialogRef.close()">
        <mat-icon>close</mat-icon>
      </button>

      @if (photos.length > 1) {
        <button mat-icon-button class="nav-btn prev" (click)="prev()" [disabled]="currentIndex === 0">
          <mat-icon>chevron_left</mat-icon>
        </button>
        <button mat-icon-button class="nav-btn next" (click)="next()" [disabled]="currentIndex === photos.length - 1">
          <mat-icon>chevron_right</mat-icon>
        </button>
      }

      <div class="image-wrapper">
        @if (currentPhoto(); as photo) {
          <app-auth-image [photoId]="photo.photoId" variant="view" [alt]="photo.originalFileName" cssClass="preview-image"></app-auth-image>
        }
      </div>

      <div class="preview-footer">
        <div class="meta">
          @if (currentPhoto(); as photo) {
          <strong>{{ photo.originalFileName }}</strong>
          @if (photo.caption) {
            <p>{{ photo.caption }}</p>
          }
          @if (photo.taggedGuests.length) {
            <div class="tags">
              @for (guest of photo.taggedGuests; track guest.userId) {
                <span class="tag">{{ guest.name }}</span>
              }
            </div>
          }
          }
        </div>
        <button mat-flat-button color="primary" (click)="download()">
          <mat-icon>download</mat-icon> Download
        </button>
      </div>
    </div>
  `,
  styles: [`
    .preview-container { position: relative; background: #111; color: #fff; min-height: 70vh; display: flex; flex-direction: column; }
    .close-btn { position: absolute; top: 8px; right: 8px; z-index: 2; color: #fff; }
    .nav-btn { position: absolute; top: 50%; transform: translateY(-50%); z-index: 2; color: #fff; }
    .nav-btn.prev { left: 8px; }
    .nav-btn.next { right: 8px; }
    .image-wrapper { flex: 1; display: flex; align-items: center; justify-content: center; padding: 48px 56px; min-height: 50vh; }
    :host ::ng-deep .preview-image { max-height: 65vh; max-width: 100%; width: auto !important; height: auto !important; object-fit: contain !important; }
    .preview-footer { display: flex; justify-content: space-between; align-items: flex-end; gap: 16px; padding: 16px 24px; background: rgba(0,0,0,0.6); }
    .meta p { margin: 4px 0; opacity: 0.85; }
    .tags { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 8px; }
    .tag { background: rgba(255,255,255,0.15); padding: 2px 8px; border-radius: 12px; font-size: 12px; }
  `]
})
export class PhotoPreviewDialogComponent {
  photos: Photo[] = [];
  currentIndex = 0;
  currentPhoto = signal<Photo | null>(null);

  constructor(
    public dialogRef: MatDialogRef<PhotoPreviewDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: PhotoPreviewDialogData,
    private photoService: PhotoService
  ) {
    this.photos = data.photos.length ? data.photos : [data.photo];
    this.currentIndex = this.photos.findIndex(p => p.photoId === data.photo.photoId);
    if (this.currentIndex < 0) this.currentIndex = 0;
    this.currentPhoto.set(this.photos[this.currentIndex]);
  }

  prev(): void {
    if (this.currentIndex > 0) {
      this.currentIndex--;
      this.currentPhoto.set(this.photos[this.currentIndex]);
    }
  }

  next(): void {
    if (this.currentIndex < this.photos.length - 1) {
      this.currentIndex++;
      this.currentPhoto.set(this.photos[this.currentIndex]);
    }
  }

  download(): void {
    const photo = this.currentPhoto();
    if (!photo) return;
    this.photoService.downloadPhoto(photo.photoId, photo.originalFileName);
  }
}
