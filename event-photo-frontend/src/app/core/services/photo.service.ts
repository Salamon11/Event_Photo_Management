import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Photo, PhotoGuestTagRequest, PhotoUpdateRequest } from '../models/photo.model';
import { PageResponse } from '../models/page.model';

@Injectable({ providedIn: 'root' })
export class PhotoService {
  private readonly baseUrl = `${environment.apiBaseUrl}/photos`;

  constructor(private http: HttpClient) {}

  uploadPhotos(eventId: string, files: File[]): Observable<Photo[]> {
    const formData = new FormData();
    files.forEach(file => formData.append('files', file));
    return this.http.post<Photo[]>(`${this.baseUrl}/events/${eventId}/upload`, formData);
  }

  getEventPhotos(eventId: string, search = '', page = 0, size = 20): Observable<PageResponse<Photo>> {
    const params = this.buildParams(search, page, size);
    return this.http.get<PageResponse<Photo>>(`${this.baseUrl}/events/${eventId}`, { params });
  }

  getAllPhotos(search = '', page = 0, size = 20): Observable<PageResponse<Photo>> {
    const params = this.buildParams(search, page, size);
    return this.http.get<PageResponse<Photo>>(`${this.baseUrl}/admin/all`, { params });
  }

  getPhotoById(photoId: string): Observable<Photo> {
    return this.http.get<Photo>(`${this.baseUrl}/${photoId}`);
  }

  updatePhoto(photoId: string, request: PhotoUpdateRequest): Observable<Photo> {
    return this.http.put<Photo>(`${this.baseUrl}/${photoId}`, request);
  }

  deletePhoto(photoId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${photoId}`);
  }

  tagGuests(photoId: string, request: PhotoGuestTagRequest): Observable<Photo> {
    return this.http.post<Photo>(`${this.baseUrl}/${photoId}/tag`, request);
  }

  untagGuest(photoId: string, userId: string): Observable<Photo> {
    return this.http.delete<Photo>(`${this.baseUrl}/${photoId}/tag/${userId}`);
  }

  loadImage(photoId: string, variant: 'thumbnail' | 'view' | 'download'): Observable<string> {
    const endpoint = variant === 'thumbnail' ? 'thumbnail' : variant === 'view' ? 'view' : 'download';
    return this.http.get(`${this.baseUrl}/${photoId}/${endpoint}`, { responseType: 'blob' }).pipe(
      map(blob => URL.createObjectURL(blob))
    );
  }

  downloadPhoto(photoId: string, fileName: string): void {
    this.http.get(`${this.baseUrl}/${photoId}/download`, { responseType: 'blob' }).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = fileName;
        link.click();
        URL.revokeObjectURL(url);
      }
    });
  }

  private buildParams(search: string, page: number, size: number): HttpParams {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    return params;
  }
}
