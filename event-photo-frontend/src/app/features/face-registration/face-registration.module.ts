import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialogModule } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBarModule } from '@angular/material/snack-bar';
import { MatStepperModule } from '@angular/material/stepper';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterModule } from '@angular/router';

import { FaceRegistrationRoutingModule } from './face-registration-routing.module';
import { FaceRegistrationComponent } from './face-registration.component';
import { CameraCaptureComponent } from './camera-capture/camera-capture.component';
import { UploadPhotoComponent } from './upload-photo/upload-photo.component';
import { RegistrationSuccessComponent } from './registration-success/registration-success.component';
import { FaceRegistrationService } from '../../core/services/face-registration.service';

@NgModule({
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSnackBarModule,
    MatStepperModule,
    MatToolbarModule,
    RouterModule,
    FaceRegistrationRoutingModule,
    FaceRegistrationComponent,
    CameraCaptureComponent,
    UploadPhotoComponent,
    RegistrationSuccessComponent
  ],
})
export class FaceRegistrationModule { }
