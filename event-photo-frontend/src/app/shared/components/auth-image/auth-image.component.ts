import { Component, Input, OnDestroy, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PhotoService } from '../../../core/services/photo.service';

@Component({
  selector: 'app-auth-image',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (imageUrl()) {
      <img [src]="imageUrl()" [alt]="alt" [class]="cssClass">
    } @else if (loading()) {
      <div class="image-placeholder" [class]="cssClass"></div>
    }
  `,
  styles: [`
    img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .image-placeholder { background: #e0e0e0; animation: pulse 1.5s infinite; }
    @keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.5; } }
  `]
})
export class AuthImageComponent implements OnInit, OnDestroy {
  @Input({ required: true }) photoId!: string;
  @Input() variant: 'thumbnail' | 'view' = 'thumbnail';
  @Input() alt = 'Photo';
  @Input() cssClass = '';

  imageUrl = signal<string | null>(null);
  loading = signal(true);

  constructor(private photoService: PhotoService) {}

  ngOnInit(): void {
    this.photoService.loadImage(this.photoId, this.variant).subscribe({
      next: (url) => {
        this.imageUrl.set(url);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  ngOnDestroy(): void {
    const url = this.imageUrl();
    if (url) {
      URL.revokeObjectURL(url);
    }
  }
}
