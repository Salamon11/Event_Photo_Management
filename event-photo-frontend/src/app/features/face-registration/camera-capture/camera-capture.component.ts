import { Component, Inject, OnInit, OnDestroy } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';

@Component({
  selector: 'app-camera-capture',
  templateUrl: './camera-capture.component.html',
  styleUrls: ['./camera-capture.component.scss']
})
export class CameraCaptureComponent implements OnInit, OnDestroy {
  videoElement: HTMLVideoElement | null = null;
  canvasElement: HTMLCanvasElement | null = null;
  stream: MediaStream | null = null;
  capturedImage: string | null = null;
  isLoading = false;
  facingMode = 'user'; // 'user' for front camera, 'environment' for rear

  constructor(
    private dialogRef: MatDialogRef<CameraCaptureComponent>,
    private snackBar: MatSnackBar,
    @Inject(MAT_DIALOG_DATA) public data: any
  ) { }

  ngOnInit(): void {
    this.initializeCamera();
  }

  ngOnDestroy(): void {
    this.stopCamera();
  }

  initializeCamera(): void {
    this.isLoading = true;

    const constraints = {
      video: {
        facingMode: this.facingMode,
        width: { ideal: 1280 },
        height: { ideal: 720 }
      }
    };

    navigator.mediaDevices.getUserMedia(constraints)
      .then(stream => {
        this.stream = stream;
        setTimeout(() => {
          this.videoElement = document.getElementById('video') as HTMLVideoElement;
          if (this.videoElement) {
            this.videoElement.srcObject = stream;
            this.isLoading = false;
          }
        }, 100);
      })
      .catch(error => {
        console.error('Error accessing camera:', error);
        this.snackBar.open('Could not access camera. Please check permissions.', 'Close', { duration: 3000 });
        this.isLoading = false;
      });
  }

  stopCamera(): void {
    if (this.stream) {
      this.stream.getTracks().forEach(track => track.stop());
    }
  }

  capturePhoto(): void {
    if (!this.videoElement) return;

    this.canvasElement = document.createElement('canvas');
    this.canvasElement.width = this.videoElement.videoWidth;
    this.canvasElement.height = this.videoElement.videoHeight;

    const context = this.canvasElement.getContext('2d');
    if (context) {
      context.drawImage(this.videoElement, 0, 0, this.canvasElement.width, this.canvasElement.height);
      this.capturedImage = this.canvasElement.toDataURL('image/jpeg');
    }
  }

  retakePhoto(): void {
    this.capturedImage = null;
  }

  switchCamera(): void {
    this.facingMode = this.facingMode === 'user' ? 'environment' : 'user';
    this.stopCamera();
    this.initializeCamera();
  }

  confirmPhoto(): void {
    if (!this.capturedImage) {
      this.snackBar.open('Please capture a photo first', 'Close', { duration: 3000 });
      return;
    }

    this.dialogRef.close({
      imageData: this.capturedImage
    });
  }

  cancel(): void {
    this.dialogRef.close();
  }
}