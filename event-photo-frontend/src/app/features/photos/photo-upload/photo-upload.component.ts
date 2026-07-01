import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar } from '@angular/material/snack-bar';
import { EventService } from '../../../core/services/event.service';
import { PhotoService } from '../../../core/services/photo.service';
import { Event as AppEvent } from '../../../core/models/event.model';

@Component({
  selector: 'app-photo-upload',
  standalone: true,
  imports: [
    CommonModule, RouterModule, MatCardModule, MatButtonModule,
    MatIconModule, MatProgressSpinnerModule
  ],
  templateUrl: './photo-upload.component.html',
  styleUrl: './photo-upload.component.scss'
})
export class PhotoUploadComponent implements OnInit {
  event: AppEvent | null = null;
  selectedFiles: File[] = [];
  isDragging = false;
  uploading = false;
  loading = true;
  errorMessage: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private eventService: EventService,
    private photoService: PhotoService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    const eventId = this.route.snapshot.paramMap.get('eventId');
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

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = true;
  }

  onDragLeave(): void {
    this.isDragging = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = false;
    if (event.dataTransfer?.files) {
      this.addFiles(Array.from(event.dataTransfer.files));
    }
  }

  onFileSelected(domEvent: Event): void {
    const input = domEvent.target as HTMLInputElement;
    if (input.files) {
      this.addFiles(Array.from(input.files));
      input.value = '';
    }
  }

  addFiles(files: File[]): void {
    const images = files.filter(f => f.type.startsWith('image/'));
    this.selectedFiles = [...this.selectedFiles, ...images];
    if (images.length < files.length) {
      this.snackBar.open('Only image files are allowed', 'Close', { duration: 3000 });
    }
  }

  removeFile(index: number): void {
    this.selectedFiles = this.selectedFiles.filter((_, i) => i !== index);
  }

  upload(): void {
    if (!this.event || this.selectedFiles.length === 0) return;

    this.uploading = true;
    this.photoService.uploadPhotos(this.event.eventId, this.selectedFiles).subscribe({
      next: (photos) => {
        this.uploading = false;
        this.selectedFiles = [];
        this.snackBar.open(`${photos.length} photo(s) uploaded successfully`, 'Close', { duration: 3000 });
      },
      error: () => {
        this.uploading = false;
        this.snackBar.open('Upload failed. Please try again.', 'Close', { duration: 3000 });
      }
    });
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
  }
}
