import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class FaceRegistrationService {
  private apiUrl = `${environment.apiBaseUrl}/face-registration`;

  constructor(private http: HttpClient) { }

  registerWithGooglePhoto(photoUrl: string): Observable<any> {
    // This would need the registration ID from the current user's context
    // For now, we'll use a placeholder
    const registrationId = 'placeholder-registration-id';
    return this.http.post(`${this.apiUrl}/google-photo/${registrationId}`, { photoUrl });
  }

  registerWithUploadedPhoto(file: File): Observable<any> {
    // This would need the registration ID from the current user's context
    const registrationId = 'placeholder-registration-id';

    const formData = new FormData();
    formData.append('file', file);

    return this.http.post(`${this.apiUrl}/update-photo/${registrationId}`, formData, {
      headers: new HttpHeaders({
        // No Content-Type header for multipart/form-data
      })
    });
  }

  registerWithCapturedPhoto(imageData: string): Observable<any> {
    // This would need the registration ID from the current user's context
    const registrationId = 'placeholder-registration-id';

    // Convert base64 to blob
    const byteString = atob(imageData.split(',')[1]);
    const mimeString = imageData.split(',')[0].split(':')[1].split(';')[0];
    const ab = new ArrayBuffer(byteString.length);
    const ia = new Uint8Array(ab);

    for (let i = 0; i < byteString.length; i++) {
      ia[i] = byteString.charCodeAt(i);
    }

    const blob = new Blob([ab], { type: mimeString });
    const file = new File([blob], 'captured-photo.jpg', { type: mimeString });

    return this.registerWithUploadedPhoto(file);
  }

  getRegistrationStatus(): Observable<any> {
    // This would need the registration ID from the current user's context
    const registrationId = 'placeholder-registration-id';
    return this.http.get(`${this.apiUrl}/status/${registrationId}`);
  }

  // Helper method to get current user's registration ID
  private getCurrentRegistrationId(): string {
    // This would be implemented based on how the application stores user context
    // For now, return a placeholder
    return 'placeholder-registration-id';
  }
}