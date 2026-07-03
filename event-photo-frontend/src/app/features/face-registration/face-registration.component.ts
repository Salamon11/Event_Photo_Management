import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { FaceRegistrationService } from '../../core/services/face-registration.service';
import { CameraCaptureComponent } from './camera-capture/camera-capture.component';
import { UploadPhotoComponent } from './upload-photo/upload-photo.component';

@Component({
  selector: 'app-face-registration',
  templateUrl: './face-registration.component.html',
  styleUrls: ['./face-registration.component.scss']
})
export class FaceRegistrationComponent implements OnInit {
  registrationForm: FormGroup;
  isLoading = false;
  userProfile: any;
  hasProfilePicture = false;
  profilePictureUrl: string | null = null;
  currentStep = 0;

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private faceRegistrationService: FaceRegistrationService,
    private dialog: MatDialog,
    private snackBar: MatSnackBar,
    private router: Router
  ) {
    this.registrationForm = this.fb.group({
      useGooglePhoto: [false]
    });
  }

  ngOnInit(): void {
    this.loadUserProfile();
    this.checkRegistrationStatus();
  }

  loadUserProfile(): void {
    this.isLoading = true;
    this.authService.fetchCurrentUser().subscribe({
      next: (profile) => {
        this.userProfile = profile;
        this.hasProfilePicture = !!profile.profilePicture;
        this.profilePictureUrl = profile.profilePicture || null;
        this.isLoading = false;
      },
      error: (err) => {
        console.error('Failed to load user profile:', err);
        this.snackBar.open('Failed to load user profile', 'Close', { duration: 3000 });
        this.isLoading = false;
      }
    });
  }

  checkRegistrationStatus(): void {
    this.faceRegistrationService.getRegistrationStatus().subscribe({
      next: (status) => {
        if (status.registrationStatus === 'COMPLETED') {
          this.router.navigate(['/face-registration/success']);
        }
      },
      error: (err) => {
        console.error('Failed to check registration status:', err);
      }
    });
  }

  continueWithGooglePhoto(): void {
    if (!this.profilePictureUrl) {
      this.snackBar.open('No profile picture available', 'Close', { duration: 3000 });
      return;
    }

    this.isLoading = true;
    this.faceRegistrationService.registerWithGooglePhoto(this.profilePictureUrl).subscribe({
      next: (response) => {
        this.isLoading = false;
        this.router.navigate(['/face-registration/success']);
      },
      error: (err) => {
        console.error('Failed to register with Google photo:', err);
        this.snackBar.open('Failed to register with Google photo', 'Close', { duration: 3000 });
        this.isLoading = false;
      }
    });
  }

  uploadAnotherPhoto(): void {
    const dialogRef = this.dialog.open(UploadPhotoComponent, {
      width: '500px',
      data: {}
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result) {
        this.isLoading = true;
        this.faceRegistrationService.registerWithUploadedPhoto(result.file).subscribe({
          next: (response) => {
            this.isLoading = false;
            this.router.navigate(['/face-registration/success']);
          },
          error: (err) => {
            console.error('Failed to register with uploaded photo:', err);
            this.snackBar.open('Failed to register with uploaded photo', 'Close', { duration: 3000 });
            this.isLoading = false;
          }
        });
      }
    });
  }

  captureSelfie(): void {
    const dialogRef = this.dialog.open(CameraCaptureComponent, {
      width: '600px',
      height: '500px',
      data: {}
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result) {
        this.isLoading = true;
        this.faceRegistrationService.registerWithCapturedPhoto(result.imageData).subscribe({
          next: (response) => {
            this.isLoading = false;
            this.router.navigate(['/face-registration/success']);
          },
          error: (err) => {
            console.error('Failed to register with captured photo:', err);
            this.snackBar.open('Failed to register with captured photo', 'Close', { duration: 3000 });
            this.isLoading = false;
          }
        });
      }
    });
  }

  nextStep(): void {
    this.currentStep++;
  }

  prevStep(): void {
    this.currentStep--;
  }
}